package local.tv.hue;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** A Hue stop action affects every member of its Entertainment configuration. */
final class EntertainmentAreaSelection {
 private final Set<String> services = new HashSet<>();
 private final Set<String> lights = new HashSet<>();
 final String name;

 EntertainmentAreaSelection(JSONObject source, JSONArray lightResources, EntertainmentMapping.Entry[] mapping,
                            List<RootSyncCore.Lamp> lamps) throws Exception {
  Set<Integer> channelIds = new HashSet<>();
  for (EntertainmentMapping.Entry entry : mapping) channelIds.add(entry.channelId);
  JSONArray channels = source.getJSONArray("channels");
  for (int i = 0; i < channels.length(); i++) {
   JSONObject channel = channels.getJSONObject(i);
   if (channelIds.contains(channel.getInt("channel_id"))) services.add(channelService(channel));
  }
  TreeSet<Integer> lampIds = new TreeSet<>();
  for (RootSyncCore.Lamp lamp : lamps) lampIds.add(lamp.id);
  for (int i = 0; i < lightResources.length(); i++) {
   JSONObject light = lightResources.getJSONObject(i);
   String path = light.optString("id_v1");
   if (path.matches("/lights/[1-9][0-9]*") && lampIds.contains(Integer.parseInt(path.substring(8)))) {
    lights.add(light.getString("id"));
   }
  }
  if (services.isEmpty() || services.size() != lamps.size() || lights.size() != lamps.size())
   throw new IOException("Incomplete selection of Entertainment services");
  StringBuilder label = new StringBuilder("Ambilight TV");
  for (int id : lampIds) label.append(' ').append(id);
  name = label.substring(0, Math.min(32, label.length()));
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
  boolean nameTaken = false;
  for (int i = 0; i < areas.length(); i++) {
   JSONObject candidate = areas.getJSONObject(i);
   if (!matches(candidate)) {
    JSONObject label = candidate.optJSONObject("metadata");
    if (label != null && name.equals(label.optString("name"))) nameTaken = true;
    continue;
   }
   if (best == null || compare(candidate, best) < 0) best = candidate;
  }
  if (best == null && nameTaken) throw new JSONException("Existing subset area has different members");
  return best;
 }
 private int compare(JSONObject a, JSONObject b) throws JSONException {
  boolean preferredA = name.equals(a.getJSONObject("metadata").optString("name"));
  boolean preferredB = name.equals(b.getJSONObject("metadata").optString("name"));
  if (preferredA != preferredB) return preferredA ? -1 : 1;
  return a.getString("id").compareTo(b.getString("id"));
 }

 JSONObject createRequest(JSONObject source) throws Exception {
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
  return new JSONObject().put("metadata", new JSONObject().put("name", name))
      .put("configuration_type", source.getString("configuration_type"))
      .put("locations", new JSONObject().put("service_locations", selected));
 }
}
