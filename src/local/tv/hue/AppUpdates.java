package local.tv.hue;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

final class AppUpdates {
    private static final String REPO = "johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV";
    private static final String API = "https://api.github.com/repos/" + REPO;
    private static final String DOWNLOAD = "https://github.com/" + REPO + "/releases/download/";
    private static final int LIMIT = 64 * 1024 * 1024;
    private static boolean busy;

    static boolean enabled() { return false; }

    static String label(Context activity, String key) {
        String[] values;
        switch (key) {
            case "at_launch": values = new String[]{"Při spuštění aplikace kontrolovat aktualizace jednou denně", "Check for updates once a day when opening the app", "Beim App-Start einmal täglich nach Updates suchen", "Rechercher les mises à jour une fois par jour à l’ouverture de l’application", "Buscar actualizaciones al abrir la aplicación una vez al día", "Sprawdzaj aktualizacje raz dziennie przy uruchamianiu aplikacji"}; break;
            case "update": values = new String[]{"Aktualizovat", "Update", "Aktualisieren", "Mettre à jour", "Actualizar", "Aktualizuj"}; break;
            case "later": values = new String[]{"Později", "Later", "Später", "Plus tard", "Más tarde", "Później"}; break;
            case "diagnostics": values = new String[]{"Diagnostika aktualizací", "Update diagnostics", "Update-Diagnose", "Diagnostic des mises à jour", "Diagnóstico de actualizaciones", "Diagnostyka aktualizacji"}; break;
            case "last_auto": values = new String[]{"Poslední automatická kontrola", "Last automatic check", "Letzte automatische Prüfung", "Dernière vérification automatique", "Última comprobación automática", "Ostatnie automatyczne sprawdzenie"}; break;
            case "found": values = new String[]{"Dostupná aktualizace", "Update available", "Update verfügbar", "Mise à jour disponible", "Actualización disponible", "Dostępna aktualizacja"}; break;
            case "notifications": values = new String[]{"Oznámení o aktualizacích", "Update notifications", "Update-Benachrichtigungen", "Notifications de mise à jour", "Notificaciones de actualización", "Powiadomienia o aktualizacjach"}; break;
            case "enabled": values = new String[]{"Povoleno", "Allowed", "Erlaubt", "Autorisées", "Permitidas", "Dozwolone"}; break;
            case "blocked": values = new String[]{"Blokováno", "Blocked", "Blockiert", "Bloquées", "Bloqueadas", "Zablokowane"}; break;
            case "last_post": values = new String[]{"Poslední předání aktualizace Androidu", "Last update notice sent to Android", "Letzte Update-Meldung an Android", "Dernière notification envoyée à Android", "Último aviso enviado a Android", "Ostatnie powiadomienie wysłane do Androida"}; break;
            case "test_notice": values = new String[]{"Test oznámení", "Test notification", "Testbenachrichtigung", "Notification de test", "Notificación de prueba", "Powiadomienie testowe"}; break;
            case "sent": values = new String[]{"Předáno Androidu. Zkontrolujte panel oznámení TV.", "Sent to Android. Check the TV notification panel.", "An Android übergeben. Bitte im Benachrichtigungsbereich des TVs prüfen.", "Envoyée à Android. Vérifiez le panneau des notifications.", "Enviada a Android. Revisa el panel de notificaciones.", "Wysłano do Androida. Sprawdź panel powiadomień."}; break;
            case "failed": values = new String[]{"Kontrola selhala", "Check failed", "Prüfung fehlgeschlagen", "Échec de la vérification", "Error de comprobación", "Sprawdzanie nie powiodło się"}; break;
            case "none_found": values = new String[]{"Bez novější verze", "No newer release", "Keine neuere Version", "Aucune nouvelle version", "Sin versión nueva", "Brak nowszej wersji"}; break;
            case "frequency": values = new String[]{"Automatické kontroly aktualizací", "Automatic update checks", "Automatische Update-Prüfung", "Recherche automatique de mises à jour", "Búsqueda automática de actualizaciones", "Automatyczne sprawdzanie aktualizacji"}; break;
            case "off": values = new String[]{"Vypnuto", "Off", "Aus", "Désactivée", "Desactivada", "Wyłączone"}; break;
            case "daily": values = new String[]{"Denně", "Daily", "Täglich", "Tous les jours", "Diaria", "Codziennie"}; break;
            case "weekly": values = new String[]{"Týdně", "Weekly", "Wöchentlich", "Chaque semaine", "Semanal", "Co tydzień"}; break;
            case "monthly": values = new String[]{"Měsíčně", "Monthly", "Monatlich", "Chaque mois", "Mensual", "Co miesiąc"}; break;
            case "include_beta": values = new String[]{"Zahrnout beta verze", "Include beta releases", "Betaversionen einschließen", "Inclure les versions bêta", "Incluir versiones beta", "Uwzględnij wersje beta"}; break;
            case "review_update": values = new String[]{"Otevřete aplikaci a zkontrolujte aktualizaci.", "Open the app to review the update.", "Öffnen Sie die App, um das Update anzusehen.", "Ouvrez l’application pour consulter la mise à jour.", "Abre la aplicación para ver la actualización.", "Otwórz aplikację, aby zobaczyć aktualizację."}; break;
            case "schedule_failed": values = new String[]{"Kontrolu se nepodařilo naplánovat.", "Could not schedule update checks.", "Die Update-Prüfung konnte nicht geplant werden.", "Impossible de planifier les mises à jour.", "No se pudo programar la comprobación.", "Nie udało się zaplanować sprawdzania aktualizacji."}; break;
            case "permission_settings": values = new String[]{"Oprávnění k instalaci", "Installation permission", "Installationsberechtigung", "Autorisation d’installation", "Permiso de instalación", "Uprawnienie do instalacji"}; break;
            case "permission_help": values = new String[]{"Aby mohla aplikace Ambilight + Hue instalovat stažené aktualizace, povolte jí v nastavení Androidu instalaci neznámých aplikací. Zelená fajfka znamená, že oprávnění již má.", "To install downloaded updates, Ambilight + Hue needs permission to install unknown apps. Select Installation permission to change this in Android settings. A green checkmark means permission is already granted.", "Damit Ambilight + Hue heruntergeladene Updates installieren kann, benötigt die App die Berechtigung zur Installation unbekannter Apps. Wählen Sie Installationsberechtigung, um dies in den Android-Einstellungen zu ändern. Ein grünes Häkchen bedeutet, dass die Berechtigung bereits erteilt wurde.", "Pour installer les mises à jour téléchargées, Ambilight + Hue doit être autorisée à installer des applications inconnues. Sélectionnez Autorisation d’installation pour modifier ce réglage dans Android. Une coche verte indique que l’autorisation est accordée.", "Para instalar las actualizaciones descargadas, Ambilight + Hue necesita permiso para instalar aplicaciones desconocidas. Selecciona Permiso de instalación para cambiarlo en los ajustes de Android. Una marca verde indica que el permiso ya está concedido.", "Aby instalować pobrane aktualizacje, Ambilight + Hue potrzebuje uprawnienia do instalowania nieznanych aplikacji. Wybierz Uprawnienie do instalacji, aby zmienić to w ustawieniach Androida. Zielony znacznik oznacza, że uprawnienie zostało przyznane."}; break;
            case "permission_unavailable": values = new String[]{"Na této TV se nepodařilo otevřít nastavení instalace neznámých aplikací.", "This TV could not open the settings for installing unknown apps.", "Die Einstellungen für die Installation unbekannter Apps konnten auf diesem Fernseher nicht geöffnet werden.", "Ce téléviseur n’a pas pu ouvrir les paramètres d’installation des applications inconnues.", "Este televisor no ha podido abrir los ajustes para instalar aplicaciones desconocidas.", "Na tym telewizorze nie udało się otworzyć ustawień instalowania nieznanych aplikacji."}; break;
            case "legacy_asset_hint": values = new String[]{"Nabízejí se pouze podepsané aktualizace označené pro Android 5.", "Only signed updates explicitly marked for Android 5 are offered.", "Es werden nur signierte, ausdrücklich für Android 5 markierte Updates angeboten.", "Seules les mises à jour signées et explicitement destinées à Android 5 sont proposées.", "Solo se ofrecen actualizaciones firmadas y marcadas explícitamente para Android 5.", "Oferowane są tylko podpisane aktualizacje wyraźnie oznaczone jako przeznaczone dla Androida 5."}; break;
            case "manual_update": values = new String[]{"Kontrola aktualizací je v tomto soukromém portu vypnutá. Nainstalujte aktualizace ručně přes ADB.", "Update checks are disabled in this private port. Install updates manually using ADB.", "Die Update-Prüfung ist in diesem privaten Port deaktiviert. Updates bitte manuell über ADB installieren.", "La recherche de mises à jour est désactivée dans ce port privé. Installez-les manuellement via ADB.", "La búsqueda de actualizaciones está desactivada en esta adaptación privada. Instálalas manualmente mediante ADB.", "Sprawdzanie aktualizacji jest wyłączone w tej prywatnej wersji. Instaluj je ręcznie przez ADB."}; break;
            case "check": values = new String[]{"Zkontrolovat aktualizace", "Check for updates", "Nach Updates suchen", "Rechercher des mises à jour", "Buscar actualizaciones", "Sprawdź aktualizacje"}; break;
            case "current": values = new String[]{"Vaše verze této aplikace je aktuální.", "Your version of this app is up to date.", "Ihre App-Version ist aktuell.", "Votre version de l’application est à jour.", "Tu versión de la aplicación está actualizada.", "Masz aktualną wersję aplikacji."}; break;
            case "available": values = new String[]{"Je dostupná verze %s. Chcete ji stáhnout a nainstalovat? Vaše nastavení zůstane uložené.", "Version %s is available. Download and install it? Your settings will be preserved.", "Version %s ist verfügbar. Möchten Sie sie herunterladen und installieren? Ihre Einstellungen bleiben erhalten.", "La version %s est disponible. Voulez-vous la télécharger et l’installer ? Vos réglages seront conservés.", "La versión %s está disponible. ¿Quieres descargarla e instalarla? Se conservarán tus ajustes.", "Dostępna jest wersja %s. Pobrać i zainstalować? Twoje ustawienia zostaną zachowane."}; break;
            case "install": values = new String[]{"Stáhnout a aktualizovat", "Download and update", "Herunterladen und aktualisieren", "Télécharger et mettre à jour", "Descargar y actualizar", "Pobierz i zaktualizuj"}; break;
            case "permission": values = new String[]{"Povolte instalaci pro tuto aplikaci a vraťte se tlačítkem Zpět. Aktualizace bude pokračovat.", "Allow this app to install updates, then press Back. Your selected update will continue.", "Erlauben Sie Installationen aus dieser Quelle und drücken Sie Zurück. Das ausgewählte Update wird fortgesetzt.", "Autorisez les installations depuis cette application, puis appuyez sur Retour. La mise à jour reprendra.", "Permite instalar desde esta aplicación y pulsa Atrás. La actualización continuará.", "Zezwól tej aplikacji na instalację i naciśnij Wstecz. Aktualizacja zostanie wznowiona."}; break;
            case "checking": values = new String[]{"Kontroluji vydání na GitHubu…", "Checking GitHub releases…", "GitHub-Veröffentlichungen werden geprüft …", "Recherche de versions sur GitHub…", "Consultando las versiones en GitHub…", "Sprawdzanie wersji w GitHub…"}; break;
            case "downloading": values = new String[]{"Stahuji a ověřuji aktualizaci…", "Downloading and verifying the update…", "Das Update wird heruntergeladen und geprüft …", "Téléchargement et vérification de la mise à jour…", "Descargando y verificando la actualización…", "Pobieranie i weryfikowanie aktualizacji…"}; break;
            default: values = new String[]{"Aktualizaci se nepodařilo ověřit nebo zahájit.", "Could not verify or start the update.", "Das Update konnte nicht geprüft oder gestartet werden.", "Impossible de vérifier ou de lancer la mise à jour.", "No se pudo verificar o iniciar la actualización.", "Nie udało się zweryfikować ani rozpocząć aktualizacji."};
        }
        switch (activity.getResources().getConfiguration().locale.getLanguage()) {
            case "cs": return values[0];
            case "de": return values[2];
            case "fr": return values[3];
            case "es": return values[4];
            case "pl": return values[5];
            default: return values[1];
        }
    }

    static void showOptions(RootAreasActivity activity, boolean focusPermission) {
        if (!enabled()) {
            message(activity, "manual_update");
            return;
        }
        LinearLayout options = new LinearLayout(activity);
        options.setOrientation(LinearLayout.VERTICAL);
        Button check = new Button(activity);
        check.setText(label(activity, "check"));
        options.addView(check);
        boolean legacyPlatform = android.os.Build.VERSION.SDK_INT < 26;
        Button permission = null;
        String title = null;
        if (legacyPlatform) {
            TextView hint = new TextView(activity);
            hint.setText(label(activity, "legacy_asset_hint"));
            options.addView(hint);
        } else {
            UpdateChecks.addOptions(activity, options);
            permission = new Button(activity);
            title = label(activity, "permission_settings");
            boolean granted = activity.getPackageManager().canRequestPackageInstalls();
            permission.setText(UiColors.marks((granted ? "✓ " : "") + title));
            options.addView(permission);
        }
        for (int i = 0; i < options.getChildCount(); i++) {
            MenuStyle.apply(options.getChildAt(i));
        }
        if (permission != null) {
            InfoBadge.attach(permission, 14);
            TextView hint = new TextView(activity);
            hint.setGravity(android.view.Gravity.CENTER);
            hint.setText("ⓘ  " + DirectText.get(activity, "calibration_help_hint"));
            options.addView(hint);
        }
        android.widget.ScrollView scroll=new android.widget.ScrollView(activity);
        scroll.addView(options);
        AlertDialog menu = new AlertDialog.Builder(activity)
                .setTitle(label(activity, "check"))
                .setView(scroll)
                .setNegativeButton(Strings.get(activity, "back"), null).create();
        // Keep the focused button under the progress and result dialogs.
        check.setOnClickListener(v -> check(activity));
        if (permission != null) {
            Button installPermission = permission;
            String permissionTitle = title;
            installPermission.setOnLongClickListener(v -> {
                new AlertDialog.Builder(activity).setTitle(permissionTitle).setMessage(label(activity, "permission_help"))
                        .setPositiveButton(android.R.string.ok, null).show();
                return true;
            });
            installPermission.setOnClickListener(v -> {
                try {
                    activity.manageInstallPermission();
                    menu.dismiss();
                } catch (android.content.ActivityNotFoundException | SecurityException unavailable) {
                    message(activity, "permission_unavailable");
                }
            });
        }
        Button installPermission = permission;
        menu.setOnShowListener(dialog -> {
            MenuStyle.apply(menu.getButton(AlertDialog.BUTTON_NEGATIVE));
            (focusPermission && installPermission != null ? installPermission : check).requestFocus();
        });
        menu.show();
    }

    static JSONObject findRelease(String installedVersion, boolean previews) throws Exception {
        return findRelease(installedVersion, previews, android.os.Build.VERSION.SDK_INT < 26);
    }

    static JSONObject findRelease(String installedVersion, boolean previews, boolean legacyPlatform) throws Exception {
        if (!enabled()) throw new IOException("Automatic updates are disabled");
        JSONArray releases = previews ? new JSONArray(text(API + "/releases?per_page=100"))
                : new JSONArray().put(new JSONObject(text(API + "/releases/latest")));
        JSONObject best = null;
        for (int i = 0; i < releases.length(); i++) {
            JSONObject release = releases.getJSONObject(i);
            String tag = release.getString("tag_name");
            if (release.getBoolean("draft") || !UpdateVersion.eligible(tag, release.getBoolean("prerelease"), previews)
                    || UpdateVersion.compare(tag, installedVersion) <= 0
                    || best != null && UpdateVersion.compare(tag, best.getString("tag_name")) <= 0) continue;
            String branch = release.getBoolean("prerelease") ? "development" : "main";
            String status = new JSONObject(text(API + "/compare/" + Uri.encode(tag) + "..." + branch)).getString("status");
            if ("identical".equals(status) || "ahead".equals(status)) {
                String asset = apkAsset(release.getJSONArray("assets"), legacyPlatform);
                if (asset != null) best = release;
            }
        }
        return best;
    }

    static void check(RootAreasActivity activity) {
        if (!enabled()) {
            message(activity, "manual_update");
            return;
        }
        if (busy) return;
        UpdateChecks.cancelLaunchCheck();
        run(activity, "checking", () -> {
            String version = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0).versionName;
            boolean legacyPlatform = android.os.Build.VERSION.SDK_INT < 26;
            JSONObject best = findRelease(version, UpdateChecks.includeBeta(activity, version), legacyPlatform);
            if (best != null) {
                String tag = best.getString("tag_name");
                String asset = apkAsset(best.getJSONArray("assets"), legacyPlatform);
                return () -> {
                    UpdateChecks.manualResult(activity,tag);
                    new AlertDialog.Builder(activity)
                        .setMessage(String.format(label(activity, "available"), tag)+"\n\n"+SetupStrings.get(activity,"reopen"))
                        .setPositiveButton(label(activity,"install"),(dialog, which)->install(activity,asset,tag))
                        .setNegativeButton(Strings.get(activity,"cancel"),null).show();
                };
            }
            return () -> {
                UpdateChecks.manualResult(activity,null);
                message(activity, "current");
            };
        });
    }

    private static String apkAsset(JSONArray assets, boolean legacyPlatform) throws Exception {
        for (int i = 0; i < assets.length(); i++) {
            JSONObject item = assets.getJSONObject(i);
            String name = item.getString("name");
            String url = item.getString("browser_download_url");
            String pattern = legacyPlatform
                    ? "(?i)ambilight[-_]hue[-_]android5(?:[-_].*)?\\.apk"
                    : "(?i)ambilight[-_]hue[-_].*\\.apk";
            if (name.matches(pattern) && url.startsWith(DOWNLOAD)) return url;
        }
        return null;
    }

    static void install(RootAreasActivity activity, String asset, String tag) {
        if (!enabled()) {
            message(activity, "manual_update");
            return;
        }
        PackageManager manager = activity.getPackageManager();
        if (android.os.Build.VERSION.SDK_INT >= 26 && !manager.canRequestPackageInstalls()) {
            new AlertDialog.Builder(activity).setMessage(label(activity, "permission"))
                    .setNegativeButton(Strings.get(activity, "cancel"), null)
                    .setPositiveButton(android.R.string.ok, (d, w) -> {
                        try {
                            activity.requestUpdatePermission(asset, tag);
                        } catch (RuntimeException unavailable) {
                            message(activity, "error");
                        }
                    }).show();
            return;
        }
        run(activity, "downloading", () -> {
            File apk = File.createTempFile("hue-update-", ".apk", activity.getCacheDir());
            try {
                try (OutputStream output = new FileOutputStream(apk)) { fetch(asset, output, LIMIT); }
                boolean modern = android.os.Build.VERSION.SDK_INT >= 28;
                int flags = modern ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
                PackageInfo installed = manager.getPackageInfo(activity.getPackageName(), flags);
                PackageInfo candidate = manager.getPackageArchiveInfo(apk.getPath(), flags);
                if (candidate == null || !installed.packageName.equals(candidate.packageName)
                        || code(candidate) <= code(installed)
                        || !tag.equals("v"+candidate.versionName)
                        || !sameSigner(installed, candidate, modern)) {
                    throw new IOException("APK identity, signature or version mismatch");
                }
                submit(activity, apk, code(candidate));
            } finally {
                apk.delete();
            }
            return () -> {};
        });
    }

    private static boolean sameSigner(PackageInfo installed, PackageInfo candidate, boolean modern) {
        if (modern && (installed.signingInfo == null || candidate.signingInfo == null)) return false;
        android.content.pm.Signature[] expected = modern ? installed.signingInfo.getApkContentsSigners() : installed.signatures;
        android.content.pm.Signature[] found = modern ? candidate.signingInfo.getApkContentsSigners() : candidate.signatures;
        return expected != null && expected.length > 0 && Arrays.equals(expected, found);
    }

    private static long code(PackageInfo info) {
        return android.os.Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
    }

    private static void submit(Activity activity, File apk, long target) throws IOException {
        PackageInstaller installer = activity.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(activity.getPackageName());
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
        }
        int id = installer.createSession(params);
        try (PackageInstaller.Session session = installer.openSession(id)) {
            try (InputStream input = new FileInputStream(apk);
                    OutputStream output = session.openWrite("base.apk", 0, apk.length())) {
                transfer(input, output, LIMIT);
                session.fsync(output);
            }
            UpdateSync.prepare(activity, id, target);
            Intent callback = new Intent(activity, UpdateInstallReceiver.class).putExtra(UpdateSync.EXTRA,id);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
            session.commit(PendingIntent.getBroadcast(activity, id, callback, flags).getIntentSender());
        } catch (IOException | RuntimeException error) {
            try { installer.abandonSession(id); }
            catch (RuntimeException failure) { error.addSuppressed(failure); }
            UpdateSync.cancelled(activity,id);
            throw error;
        }
    }

    private static String text(String url) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        fetch(url, output, 2 * 1024 * 1024);
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }

    private static void fetch(String address, OutputStream output, long limit) throws IOException {
        URL url = new URL(address);
        for (int redirects = 0; redirects < 5; redirects++) {
            if (!"https".equals(url.getProtocol()) || !(url.getHost().equals("api.github.com")
                    || url.getHost().equals("github.com") || url.getHost().endsWith(".githubusercontent.com"))) {
                throw new IOException("Unexpected GitHub host");
            }
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(12000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("User-Agent", "Ambilight-Hue-Android-TV");
            try {
                int code = connection.getResponseCode();
                if (code >= 300 && code < 400) {
                    String location = connection.getHeaderField("Location");
                    if (location == null) throw new IOException("Missing redirect");
                    url = new URL(url, location);
                    continue;
                }
                if (code != 200) throw new IOException("GitHub HTTP " + code);
                try (InputStream input = connection.getInputStream()) { transfer(input, output, limit); }
                return;
            } finally {
                connection.disconnect();
            }
        }
        throw new IOException("Too many redirects");
    }

    private static void transfer(InputStream input, OutputStream output, long limit) throws IOException {
        byte[] buffer = new byte[32768];
        int read;
        while ((read = input.read(buffer)) != -1) {
            limit -= read;
            if (limit < 0) throw new IOException("Response too large");
            output.write(buffer, 0, read);
        }
    }

    private interface Work { Runnable execute() throws Exception; }

    private static void run(Activity activity, String stage, Work work) {
        if (busy) return;
        busy = true;
        AlertDialog progress = new AlertDialog.Builder(activity).setMessage(label(activity, stage))
                .setCancelable(false).show();
        new Thread(() -> {
            Runnable result;
            try { result = work.execute(); }
            catch (Exception error) {
                Diagnostics.event(Diagnostics.id(), "update.error", error.getClass().getSimpleName());
                result = () -> message(activity, "error");
            }
            Runnable show = result;
            activity.runOnUiThread(() -> {
                busy = false;
                progress.dismiss();
                if (activity.isFinishing() || activity.isDestroyed()) return;
                show.run();
            });
        }, "app-update").start();
    }

    private static void message(Activity activity, String code) {
        new AlertDialog.Builder(activity).setMessage(label(activity, code))
                .setPositiveButton(android.R.string.ok, null).show();
    }
}
