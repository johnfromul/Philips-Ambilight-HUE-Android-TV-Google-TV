package local.tv.hue;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** A Hue stop action affects every member of its Entertainment configuration. */
final class EntertainmentAreaSelection {
 private final Set<String> services = new HashSet<>();
 private final Map<String,Integer> channelIdsByService = new HashMap<>();
 private final Set<String> lights = new HashSet<>();
 private static final String APP_NAME = "Ambilight+Hue TV-App";

 EntertainmentAreaSelection(JSONObject source, JSONArray lightResources, EntertainmentMapping.Entry[] mapping,
                            List<RootSyncCore.Lamp> lamps) throws Exception {
  Set<Integer> channelIds = new HashSet<>();
  for (EntertainmentMapping.Entry entry : mapping) channelIds.add(entry.channelId);
  JSONArray channels = source.getJSONArray("channels");
  for (int i = 0; i < channels.length(); i++) {
   JSONObject channel = channels.getJSONObject(i);
   int id = channel.getInt("channel_id");
   if (channelIds.contains(id)) {
    String service = channelService(channel);
    services.add(service);
    channelIdsByService.put(service,id);
   }
  }
  Set<Integer> lampIds = new HashSet<>();
  for (RootSyncCore.Lamp lamp : lamps) lampIds.add(lamp.id);
  for (int i = 0; i < lightResources.length(); i++) {
   JSONObject light = lightResources.optJSONObject(i);
   if(light==null)continue;
   String path = light.optString("id_v1");
   if (path.startsWith("/lights/") && lampIds.stream().anyMatch(id -> path.equals("/lights/"+id))) {
    lights.add(light.getString("id"));
   }
  }
  if (services.isEmpty() || services.size() != lamps.size() || lights.size() != lamps.size())
   throw new IOException("Incomplete selection of Entertainment services");

 }

 private static String reference(JSONObject ref, String type) throws JSONException {
  if (!type.equals(ref.getString("rtype")) || ref.getString("rid").isEmpty())
   throw new JSONException("Invalid Entertainment resource reference");
  return ref.getString("rid");
 }
 private static String channelService(JSONObject channel) throws JSONException {
  JSONArray members = channel.getJSONArray("members");
  if (members.length() != 1 || members.getJSONObject(0).getInt("index") != 0)
   throw new JSONException("Unsupported Entertainment channel");
  return reference(members.getJSONObject(0).getJSONObject("service"), "entertainment");
 }
 // Membership alone is enough when finding a candidate area. The actual
 // stream, however, addresses lamps by channel_id, not by service or row.
 static final class ChannelsChanged extends IOException {}
 void verifyBeforeStart(JSONObject area) throws IOException {
  if (!matches(area)) throw new HueEntertainmentApi.SelectionUnavailable();
  Map<String,Integer> actual = channelIds(area);
  if (actual == null) throw new HueEntertainmentApi.SelectionUnavailable();
  if (!actual.equals(channelIdsByService)) throw new ChannelsChanged();
 }
 private Map<String,Integer> channelIds(JSONObject area) {
  try {
   JSONArray channels = area.getJSONArray("channels");
   if (channels.length() != services.size()) return null;
   Set<Integer> ids = new HashSet<>();
   Map<String,Integer> actual = new HashMap<>();
   for (int i = 0; i < channels.length(); i++) {
    JSONObject channel = channels.getJSONObject(i);
    int id = channel.getInt("channel_id");
    String service = channelService(channel);
    if (id < 0 || id > 255 || !ids.add(id) || !services.contains(service)
        || actual.put(service,id) != null) return null;
   }
   return actual;
  } catch (JSONException malformed) { return null; }
 }
 // Only two consecutive complete observations of the same reassignment
 // count. A stale poll, missing data or a different service set is not proof.
 final class ChannelWatch {
  private Map<String,Integer> pending;
  void reset(){pending=null;}
  void observe(JSONObject area) throws ChannelsChanged {
   Map<String,Integer> actual = channelIds(area);
   if (actual == null || actual.equals(channelIdsByService)) { reset(); return; }
   if (actual.equals(pending)) throw new ChannelsChanged();
   pending=actual;
  }
 }

 boolean matches(JSONObject area) {
  try {
   JSONArray channels = area.getJSONArray("channels");
   Set<String> actual = new HashSet<>();
   for (int i = 0; i < channels.length(); i++) actual.add(channelService(channels.getJSONObject(i)));
   if (channels.length() != services.size() || !actual.equals(services)) return false;
   // Some Bridge versions omit light_services. Check it when supplied and check the physical locations, too.
   if (area.has("light_services")) {
    actual.clear();
    JSONArray refs = area.getJSONArray("light_services");
    for (int i = 0; i < refs.length(); i++) actual.add(reference(refs.getJSONObject(i), "light"));
    if (!actual.equals(lights)) return false;
   }
   JSONArray locations = area.getJSONObject("locations").getJSONArray("service_locations");
   actual.clear();
   for (int i = 0; i < locations.length(); i++)
    actual.add(reference(locations.getJSONObject(i).getJSONObject("service"), "entertainment"));
   return actual.equals(services);
  } catch (JSONException malformed) { return false; }
 }

 JSONObject find(JSONArray areas) throws JSONException {
  JSONObject best = null;
  for (int i = 0; i < areas.length(); i++) {
   JSONObject candidate = areas.getJSONObject(i);
   if (!matches(candidate)) continue;
   if (best == null || compare(candidate, best) < 0) best = candidate;
  }
  return best;
 }
 private int compare(JSONObject a, JSONObject b) throws JSONException {
  boolean preferredA = APP_NAME.equals(a.getJSONObject("metadata").optString("name"));
  boolean preferredB = APP_NAME.equals(b.getJSONObject("metadata").optString("name"));
  if (preferredA != preferredB) return preferredA ? -1 : 1;
  return a.getString("id").compareTo(b.getString("id"));
 }

 private static String availableName(JSONArray areas) throws JSONException {
  Set<String> used = new HashSet<>();
  for (int i = 0; i < areas.length(); i++) {
   JSONObject metadata = areas.getJSONObject(i).optJSONObject("metadata");
   if (metadata != null) used.add(metadata.optString("name"));
  }
  String candidate = APP_NAME;
  for (int n = 2; used.contains(candidate); n++) candidate = APP_NAME + " " + n;
  return candidate;
 }

 JSONObject createRequest(JSONObject source, JSONArray areas) throws Exception {
  JSONArray locations = source.getJSONObject("locations").getJSONArray("service_locations");
  JSONArray selected = new JSONArray();
  Set<String> found = new HashSet<>();
  for (int i = 0; i < locations.length(); i++) {
   JSONObject location = locations.getJSONObject(i);
   JSONObject service = location.getJSONObject("service");
   String id = reference(service, "entertainment");
   if (!services.contains(id)) continue;
   if (!found.add(id)) throw new IOException("Duplicate light location");
   JSONArray positions = location.optJSONArray("positions");
   if (positions == null || positions.length() == 0) positions = new JSONArray().put(location.getJSONObject("position"));
   selected.put(new JSONObject().put("service", service).put("positions", positions));
  }
  if (!found.equals(services)) throw new IOException("Selected light location missing");
  return new JSONObject().put("metadata", new JSONObject().put("name", availableName(areas)))
      .put("configuration_type", source.getString("configuration_type"))
      .put("locations", new JSONObject().put("service_locations", selected));
 }
}
