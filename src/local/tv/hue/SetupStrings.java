package local.tv.hue;
import android.content.Context;import java.util.*;
final class SetupStrings {
 static final Map<String,String[]> TEXT=new HashMap<>();
 static {
  TEXT.put("pin_pad_back",new String[]{"Zpět zruší","Back cancels","Zurück bricht ab","Retour pour annuler","Atrás cancela","Wstecz anuluje"});
  TEXT.put("pin_remote_a",new String[]{"A · Dialog (doporučeno)","A · Dialog (recommended)","A · Dialog (empfohlen)","A · Dialogue (recommandé)","A · Diálogo (recomendado)","A · Okno (zalecane)"});
  TEXT.put("pin_remote_b",new String[]{"B · Plovoucí panel","B · Floating panel","B · Schwebendes Fenster","B · Panneau flottant","B · Panel flotante","B · Panel pływający"});
  TEXT.put("pin_remote_tip",new String[]{
   "Nechte odpočet Philips otevřený. Do panelu Ambilight + Hue zadejte nový párovací kód číslicemi nebo šipkami a OK. Čtvrtá číslice jej odešle.",
   "Keep the Philips countdown open. Enter the new pairing code in Ambilight + Hue using number keys or arrows and OK. The fourth digit submits it.",
   "Den Philips-Countdown geöffnet lassen. Den neuen Kopplungscode bei Ambilight + Hue mit Ziffern oder Pfeiltasten und OK eingeben. Die vierte Ziffer sendet den Code.",
   "Gardez le compte à rebours Philips visible. Saisissez le nouveau code dans Ambilight + Hue avec les chiffres ou les flèches et OK. Le quatrième chiffre valide le code.",
   "Mantén visible la cuenta atrás de Philips. Introduce el nuevo código en Ambilight + Hue con números o flechas y OK. La cuarta cifra lo envía.",
   "Nie zamykaj odliczania Philips. Wpisz nowy kod w Ambilight + Hue cyframi lub strzałkami i OK. Czwarta cyfra wysyła kod."});
  TEXT.put("pin_panel_permission",new String[]{
   "Pouze pro B povolte zobrazení přes jiné aplikace. Vraťte se a zvolte B znovu. Po spárování můžete oprávnění odebrat. A jej nepotřebuje.",
   "Only B needs permission to display over other apps. Return and select B again. You can revoke permission after pairing. A works without it.",
   "Nur für B das Einblenden über anderen Apps erlauben. Danach zurückkehren und B erneut wählen. Die Berechtigung kann nach der Kopplung entzogen werden. A funktioniert ohne sie.",
   "Seul B nécessite le droit de superposition. Revenez et sélectionnez B à nouveau. Vous pouvez retirer ce droit après le jumelage. A fonctionne sans ce droit.",
   "Solo B necesita permiso para mostrarse sobre otras apps. Vuelve y elige B otra vez. Puedes retirar el permiso después. A funciona sin él.",
   "Tylko B wymaga wyświetlania nad innymi aplikacjami. Wróć i wybierz B ponownie. Po sparowaniu możesz cofnąć zgodę. A jej nie wymaga."});
  TEXT.put("pin_remote_missing",new String[]{"Okno není dostupné. Zkuste jiný postup.","Panel unavailable. Try another method.","Fenster nicht verfügbar. Bitte eine andere Methode wählen.","Panneau indisponible. Essayez une autre méthode.","Panel no disponible. Prueba otro método.","Panel niedostępny. Wybierz inną metodę."});

  TEXT.put("qr_pc",new String[]{"Návod pro PC a Mac","PC and Mac guide","PC- und Mac-Anleitung","Guide PC et Mac","Guía de PC y Mac","Poradnik PC i Mac"});
  TEXT.put("qr_zip",new String[]{"Stáhnout ZIP s nástroji","Download tools ZIP","ZIP mit Tools laden","Télécharger le ZIP des outils","Descargar ZIP de herramientas","Pobierz ZIP z narzędziami"});
  TEXT.put("qr_philips",new String[]{"Návod Philips","Philips support","Philips Support","Assistance Philips","Ayuda de Philips","Pomoc Philips"});
  TEXT.put("measured_selected",new String[]{
    "Zdroj změněn na JointSpace / measured. Nyní spusťte přímou synchronizaci.",
    "Switched to JointSpace / measured. Start Direct Sync now.",
    "Auf „JointSpace / measured“ umgestellt. Starten Sie jetzt die direkte Synchronisierung.",
    "JointSpace / measured sélectionné. Lancez la synchronisation directe.",
    "Se ha seleccionado JointSpace / measured. Inicia la sincronización directa.",
    "Wybrano JointSpace / measured. Uruchom synchronizację bezpośrednią."});
  TEXT.put("measured_kept_air",new String[]{
    "Nepodařilo se ověřit barvy v režimu Measured. Zdroj zůstává Air.",
    "Could not verify colours from Measured. Air is still selected.",
    "Die Farben von \"JointSpace / measured\" konnten nicht verifiziert werden. \"Ambilight Air\" bleibt ausgewählt.",
    "Impossible de vérifier les couleurs de Measured. Air reste sélectionné.",
    "No se pudieron comprobar los colores de Measured. Air sigue seleccionado.",
    "Nie udało się potwierdzić kolorów z Measured. Nadal wybrano Air."});
  TEXT.put("native_switch_only",new String[]{
   "TV hlásí jen nastavení synchronizace (zapnuto/vypnuto). Skutečný běh služby nepotvrzuje.",
   "The TV reports only the on/off setting. It cannot confirm whether sync is running.",
   "Der Fernseher meldet nur, ob die Synchronisierung ein- oder ausgeschaltet ist. Ob sie tatsächlich läuft, lässt sich nicht prüfen.",
   "Le téléviseur indique si la synchronisation est activée, sans confirmer son fonctionnement.",
   "El televisor solo indica si la sincronización está activada. No confirma si está funcionando.",
   "Telewizor podaje tylko ustawienie synchronizacji (wł./wył.). Nie potwierdza jej działania."});
  TEXT.put("native_check_lights",new String[]{
   "Pokud Hue reagují na obraz, synchronizace funguje.",
   "If the Hue lights follow the picture, sync is working.",
   "Wenn die Hue-Lampen dem Bild folgen, funktioniert die Synchronisierung.",
   "Si les lampes Hue suivent l’image, la synchronisation fonctionne.",
   "Si las luces Hue siguen la imagen, la sincronización funciona.",
   "Jeśli światła Hue reagują na obraz, synchronizacja działa."});
  TEXT.put("air_detected",new String[]{
   "TV našla přijímač Air",
   "Air receiver detected",
   "Ambilight-Air-Empfänger erkannt",
   "Récepteur Air détecté",
   "Receptor Air detectado",
   "Wykryto odbiornik Air"});
  TEXT.put("air_detected_hint",new String[]{
   "Pokud TV uvádí „Nakonfigurováno“, spusťte přímou synchronizaci.",
   "If the TV shows “Configured”, start Direct Sync.",
   "Zeigt der TV „Konfiguriert“ an, starten Sie die direkte Synchronisierung.",
   "Si le téléviseur affiche « Configuré », lancez la synchronisation directe.",
   "Si el televisor indica «Configurado», inicia la sincronización directa.",
   "Jeśli telewizor wyświetla „Skonfigurowano”, uruchom synchronizację bezpośrednią."});
  TEXT.put("air_detected_help",new String[]{
   "TV našla přijímač Air. Pokud u něj vidíte „Nakonfigurováno“, vraťte se tlačítkem Zpět a spusťte přímou synchronizaci.",
   "The TV detected the Air receiver. If it shows “Configured”, press Back and start Direct Sync.",
   "Der Fernseher hat den Ambilight-Air-Empfänger erkannt. Steht dort „Konfiguriert“, drücken Sie ZURÜCK und starten Sie die direkte Synchronisierung.",
   "Le téléviseur a détecté le récepteur Air. S’il affiche « Configuré », appuyez sur Retour et lancez la synchronisation directe.",
   "El televisor ha detectado el receptor Air. Si indica «Configurado», pulsa Atrás e inicia la sincronización directa.",
   "Telewizor wykrył odbiornik Air. Jeśli widnieje przy nim „Skonfigurowano”, naciśnij Wstecz i uruchom synchronizację bezpośrednią."});
  TEXT.put("pin_pc_first",new String[]{
   "Okno Philips může zakrýt zadání PINu. Doporučujeme průvodce pro PC / Mac. Windows vyžaduje PowerShell a ADB, Mac Terminál, Python 3 a ADB.",
   "The Philips prompt can block PIN entry. Use the PC / Mac guide. On Windows use PowerShell and ADB. On Mac use Terminal, Python 3 and ADB.",
   "Das Philips-Fenster kann die PIN-Eingabe blockieren. Wir empfehlen die Anleitung für PC / Mac. Unter Windows reichen PowerShell und ADB. Am Mac benötigen Sie Terminal, Python 3 und ADB.",
   "La fenêtre Philips peut bloquer la saisie. Utilisez le guide PC / Mac. Sous Windows, PowerShell et ADB suffisent. Sur Mac, utilisez Terminal, Python 3 et ADB.",
   "La ventana de Philips puede bloquear el PIN. Usa la guía PC / Mac. En Windows usa PowerShell y ADB. En Mac usa Terminal, Python 3 y ADB.",
   "Okno Philips może blokować wpisanie kodu PIN. Zalecamy poradnik PC / Mac. W Windows użyj PowerShell i ADB, na Macu aplikacji Terminal, Python 3 i ADB."});
  TEXT.put("pin_cancelled",new String[]{
   "TV zrušila párování. Vyžádejte nový PIN.",
   "The TV cancelled pairing. Request a new PIN.",
   "Der Fernseher hat die Kopplung abgebrochen. Fordern Sie eine neue PIN an.",
   "Le téléviseur a annulé l’association. Demandez un nouveau code PIN.",
   "El televisor canceló la vinculación. Solicita un PIN nuevo.",
   "Telewizor anulował parowanie. Poproś o nowy kod PIN."});
  TEXT.put("service_tv_label",new String[]{
   "V nastavení této TV se služba jmenuje „%s“.",
   "On this TV, look for “%s”.",
   "Auf diesem Fernseher heißt der Dienst „%s“.",
   "Sur ce téléviseur, cherchez « %s ».",
   "En este televisor, busca «%s».",
   "Na tym telewizorze szukaj nazwy „%s”."});
  TEXT.put("area_usage_help",new String[]{
   "Stav říká, kdo do oblasti posílá barvy. Světla mohou svítit i ve volné oblasti.\n\nVolná – oblast nepřijímá přenos.\nPoužívá se – probíhá přenos.\nPoužívá tato aplikace – Bridge potvrdil náš přenos.\nStav neznámý – stav se nepodařilo ověřit.\n\nNačtením přenos nepřerušíte. Před spuštěním vlastní synchronizace ukončete tu předchozí.",
   "The status shows who is streaming to the area. Lights can be on even when the area is available.\n\nAvailable – no stream.\nIn use – a stream is active.\nIn use by this app – the Bridge confirmed our stream.\nStatus unknown – we could not verify the status.\n\nLoading areas does not interrupt a stream. Stop the previous sync before starting a new one.",
   "Der Status zeigt, wer Farben an den Hue-Entertainment-Bereich sendet. Auch in einem verfügbaren Bereich können Lampen leuchten.\n\nVerfügbar – kein Stream.\nIn Verwendung – ein Stream läuft.\nVon dieser App verwendet – die Bridge hat den App-Stream bestätigt.\nStatus unbekannt – Prüfung fehlgeschlagen.\n\n\"Hue-Entertainment-Bereiche laden\" unterbricht keinen Stream. Beenden Sie die laufende Synchronisierung, bevor Sie eine neue starten.",
   "L’état indique qui utilise la zone de divertissement. Les lampes peuvent être allumées même si la zone est disponible.\n\nDisponible – aucun flux.\nEn cours d’utilisation – un flux est actif.\nUtilisée par cette application – flux confirmé par le pont.\nÉtat inconnu – vérification impossible.\n\nCharger les zones n’interrompt aucun flux. Arrêtez la synchronisation en cours avant d’en démarrer une autre.",
   "El estado indica quién transmite colores a la zona. Las luces pueden seguir encendidas aunque la zona esté disponible.\n\nDisponible – sin transmisión.\nEn uso – hay una transmisión activa.\nEn uso por esta aplicación – el Bridge confirmó nuestra transmisión.\nEstado desconocido – no se pudo comprobar.\n\nCargar zonas no interrumpe la transmisión. Detén la sincronización anterior antes de iniciar otra.",
   "Stan wskazuje, kto przesyła kolory do strefy. Lampy mogą świecić, nawet gdy strefa jest dostępna.\n\nDostępna – brak transmisji.\nW użyciu – trwa transmisja.\nUżywana przez tę aplikację – mostek potwierdził naszą transmisję.\nStan nieznany – nie udało się sprawdzić stanu.\n\nWczytanie stref nie przerywa transmisji. Przed rozpoczęciem nowej synchronizacji zatrzymaj poprzednią."});
  TEXT.put("manual_address",new String[]{"Ruční zadání IP","Manual IP entry","Manuelle IP-Eingabe","Saisie manuelle de l’adresse IP","Introducción manual de IP","Ręczne wprowadzanie adresu IP"});
  TEXT.put("native_precheck",new String[]{"Native · Příprava","Native · Preparation","Nativer Modus · Vorbereitung","Natif · Préparation","Nativo · Preparación","Natywny · Przygotowanie"});
  TEXT.put("native_check_bridge",new String[]{"Native · Ověření můstku","Native · Check Bridge","Nativer Modus · Hue-Bridge prüfen","Natif · Vérification du pont","Nativo · Comprobar puente","Natywny · Sprawdź mostek"});
  TEXT.put("native_check_tv",new String[]{"Native · Kontrola TV a jejího stavu","Native · Check TV and sync status","Nativer Modus · TV und Status prüfen","Natif · Vérification du téléviseur et de l’état","Nativo · Comprobar TV y estado","Natywny · Kontrola TV i stanu"});
  TEXT.put("native_snapshot",new String[]{"Native · Záloha nastavení","Native · Back up settings","Nativer Modus · Einstellungen sichern","Natif · Sauvegarde","Nativo · Copia de ajustes","Natywny · Kopia ustawień"});
  TEXT.put("subset_notice",new String[]{"Při pokračování může aplikace vytvořit na můstku oblast pro dostupná světla. Váš uložený výběr se nezmění.","Continuing may create a Hue area for available lights on the Bridge. Your saved selection stays unchanged.","Beim Fortfahren kann ein Hue-Entertainment-Bereich für verfügbare Lampen erstellt werden. Ihre Auswahl bleibt gespeichert.","Si vous continuez, une zone Hue pourra être créée sur le pont pour les lampes disponibles. Votre sélection enregistrée ne change pas.","Al continuar se puede crear un área Hue para las luces disponibles. Se conserva la selección guardada.","Po kontynuacji może powstać obszar Hue dla dostępnych lamp. Zapisany wybór pozostanie bez zmian."});
  TEXT.put("again",new String[]{"Zkusit znovu", "Retry", "Erneut versuchen", "Réessayer", "Reintentar", "Spróbuj ponownie"});
  TEXT.put("available_only",new String[]{"Použít dostupná", "Use available lights", "Verfügbare Lampen verwenden", "Utiliser les lampes disponibles", "Usar disponibles", "Użyj dostępnych"});
  TEXT.put("available_count",new String[]{"Dostupných světel", "Lights available", "Verfügbare Lampen", "Lampes disponibles", "Luces disponibles", "Dostępne lampy"});
  TEXT.put("skip_offline",new String[]{"Automaticky vynechávat nedostupná světla", "Skip unreachable lights automatically", "Nicht erreichbare Lampen automatisch übergehen", "Ignorer automatiquement les lampes inaccessibles", "Omitir luces inaccesibles automáticamente", "Automatycznie pomijaj niedostępne lampy"});
  TEXT.put("skip_help",new String[]{"Spustit synchronizaci i bez nedostupných světel", "Start sync with the reachable lights only", "Nur mit erreichbaren Lampen starten", "Démarrer avec les lampes accessibles uniquement", "Iniciar solo con las luces disponibles", "Uruchom synchronizację tylko z dostępnymi lampami"});
  TEXT.put("skip_explain",new String[]{
   "Vypnuto – pokud některé světlo neodpovídá, aplikace se zeptá, jak pokračovat.\n\nZapnuto – přímá synchronizace může začít s ostatními světly, pokud pro ně už existuje odpovídající oblast Hue. Jinak se aplikace zeptá.\n\nUložený výběr se nezmění. Při každém spuštění aplikace znovu zkontroluje všechna vybraná světla.",
   "Unchecked – if a light is unreachable, the app asks what to do.\n\nChecked – Direct Sync can start with the remaining lights if a matching Hue area already exists. Otherwise the app asks you.\n\nYour saved selection stays the same. Every time you start sync, the app checks all selected lights again.",
   "Nicht aktiviert – wenn eine Lampe nicht erreichbar ist, fragt die App nach.\n\nAktiviert – die direkte Synchronisierung kann mit den übrigen Lampen starten, soweit es dafür schon einen passenden Hue-Entertainment-Bereich gibt. Sonst fragt die App nach.\n\nIhre Auswahl bleibt gespeichert. Bei jedem Start der Synchronisierung prüft die App wieder alle ausgewählten Lampen.",
   "Case décochée – si une lampe est inaccessible, l’application vous demande quoi faire.\n\nCase cochée – la synchronisation directe peut démarrer avec les autres lampes si une zone de divertissement correspondante existe déjà. Sinon, l’application vous demande quoi faire.\n\nVotre sélection enregistrée ne change pas. L’application revérifie toutes les lampes sélectionnées à chaque démarrage de la synchronisation.",
   "Sin marcar – si una luz no responde, la aplicación te pregunta qué hacer.\n\nMarcada – la sincronización directa puede empezar con las demás luces si ya existe una zona Hue que coincida. De lo contrario, la aplicación te pregunta.\n\nTu selección se conserva. Cada vez que inicias la sincronización se comprueban todas las luces seleccionadas.",
   "Bez zaznaczenia – jeśli któraś lampa nie odpowiada, aplikacja zapyta, co zrobić.\n\nPo zaznaczeniu – synchronizacja bezpośrednia może się rozpocząć z pozostałymi lampami, jeśli istnieje już pasująca strefa Hue. W przeciwnym razie aplikacja zapyta, co zrobić.\n\nWybór pozostaje zapisany. Przy każdym uruchomieniu synchronizacji aplikacja ponownie sprawdza wszystkie wybrane lampy."});
  TEXT.put("skip_example",new String[]{
   "Máte pět světel a jedno je vypnuté nástěnným vypínačem. Zbývající čtyři se mohou dál synchronizovat. Světlo zhasnuté v aplikaci Hue je obvykle stále dostupné.",
   "If one of five lights has no power at the wall, the other four can still sync. A light switched off in the Hue app is usually still reachable.",
   "Wenn eine von fünf Lampen am Wandschalter ausgeschaltet ist, können die anderen vier synchronisiert werden. Eine in der Philips Hue-App ausgeschaltete Lampe ist meist noch erreichbar.",
   "Si l’une de vos cinq lampes est coupée à l’interrupteur mural, les quatre autres peuvent quand même se synchroniser. Une lampe éteinte dans l’application Hue reste généralement accessible.",
   "Si apagas una de cinco luces con el interruptor de la pared, las otras cuatro pueden sincronizarse. Una luz apagada desde la aplicación Hue suele seguir disponible.",
   "Jeśli wyłączysz jedną z pięciu lamp przełącznikiem ściennym, pozostałe cztery mogą się synchronizować. Lampa wyłączona w aplikacji Hue zwykle nadal jest dostępna."});
  TEXT.put("offline",new String[]{"Nedostupná světla. Zkontrolujte napájení.", "Unreachable lights. Check their power supply.", "Lampen nicht erreichbar. Stromversorgung prüfen.", "Lampes inaccessibles. Vérifiez leur alimentation.", "Luces inaccesibles. Compruebe la alimentación.", "Lampy są niedostępne. Sprawdź zasilanie."});
  TEXT.put("large_reply",new String[]{"Odpověď Hue Bridge je příliš velká. Exportujte diagnostiku.", "Hue Bridge response too large. Export diagnostics.", "Die Antwort der Hue-Bridge ist zu groß. Bitte exportieren Sie die Diagnosedaten.", "Réponse du pont Hue trop volumineuse. Exportez le diagnostic.", "Respuesta del Hue Bridge demasiado grande. Exporte el diagnóstico.", "Za duża odpowiedź Hue Bridge. Wyeksportuj diagnostykę."});
  TEXT.put("bad_auth",new String[]{"Můstek odmítl přístup. Ověřte párování.", "Bridge access denied. Check pairing.", "Hue-Bridge-Zugriff verweigert. Kopplung prüfen.", "Accès au pont refusé. Vérifiez l’association.", "Acceso denegado. Verifique la vinculación.", "Mostek odmówił dostępu. Sprawdź parowanie."});
  TEXT.put("empty_area",new String[]{"Prázdná oblast. Přidejte světla v aplikaci Hue.", "Empty area. Add lights in the Hue app.", "Leerer Hue-Entertainment-Bereich. Lampen in der Hue App hinzufügen.", "Zone vide. Ajoutez des lampes dans l’application Hue.", "Área vacía. Añada luces en Hue.", "Pusty obszar. Dodaj lampy w Hue."});
  TEXT.put("unsupported_area",new String[]{"Použijte oblast s 1–10 běžnými barevnými světly Hue bez segmentů.", "Use an area with 1–10 single-channel Hue colour lights.", "Hue-Entertainment-Bereich mit 1–10 einkanaligen Hue-Farblampen wählen.", "Utilisez une zone de 1 à 10 lampes Hue couleur à un canal.", "Use un área con 1–10 luces Hue de color de un canal.", "Wybierz obszar z 1–10 jednokanałowymi kolorowymi lampami Hue."});
  TEXT.put("area_busy",new String[]{"Oblast není volná. Zastavte ostatní synchronizace a zkuste to znovu.", "Area not free. Stop other syncs and retry.", "Hue-Entertainment-Bereich aktuell in Benutzung. Andere Synchronisierung beenden und erneut versuchen.", "Zone indisponible. Arrêtez les autres synchronisations et réessayez.", "Área no disponible. Detenga otras sincronizaciones y reintente.", "Obszar niedostępny. Zatrzymaj inne synchronizacje i ponów próbę."});
  TEXT.put("capture_failed",new String[]{"Nelze uložit aktuální stav světel. Ověřte dostupnost a efekty.", "Cannot save current light state. Check availability and effects.", "Lampenstatus nicht speicherbar. Verbindung und Effekte prüfen.", "État des lampes non enregistré. Vérifiez la connexion et les effets.", "No se pudo guardar el estado. Compruebe conexión y efectos.", "Nie zapisano stanu lamp. Sprawdź połączenie i efekty."});
  TEXT.put("tv_not_ready",new String[]{"TV nevrátila stav Ambilightu. Ověřte párování a zkuste to znovu.", "TV did not report Ambilight status. Check pairing and retry.", "Der Fernseher hat den Ambilight-Status nicht gemeldet. Kopplung prüfen und erneut versuchen.", "État Ambilight inconnu. Vérifiez l’association avec le téléviseur et réessayez.", "Estado de Ambilight desconocido. Compruebe la vinculación y reintente.", "Brak stanu Ambilight. Sprawdź parowanie TV i spróbuj ponownie."});
  TEXT.put("mapping_failed",new String[]{"Nelze přiřadit světla ke kanálům. Zkontrolujte oblast Hue.", "Cannot match lights to channels. Check the Hue area.", "Kanalzuordnung fehlgeschlagen. Hue-Entertainment-Bereich prüfen.", "Impossible d’associer les lampes aux canaux. Vérifiez la zone Hue.", "No se pudieron asignar canales. Revise el área Hue.", "Nie można przypisać kanałów. Sprawdź obszar Hue."});
  TEXT.put("stream_failed",new String[]{"Přenos Hue Entertainment selhal. Ověřte oblast a připojení.", "Hue Entertainment stream failed. Check area and connection.", "Hue-Entertainment-Stream fehlgeschlagen. Hue-Entertainment-Bereich und Verbindung prüfen.", "Échec du flux Hue. Vérifiez la zone et la connexion.", "Error de transmisión Hue. Revise el área y la conexión.", "Błąd transmisji Hue. Sprawdź obszar i połączenie."});
  TEXT.put("reading_lights",new String[]{"Načítám oblast a světla…", "Loading area and lights…", "Hue-Entertainment-Bereich und Lampen werden geladen…", "Chargement de la zone et des lampes…", "Cargando área y luces…", "Wczytywanie obszaru i lamp…"});
  TEXT.put("reload_lights",new String[]{"Načíst světla znovu", "Reload lights", "Lampen neu laden", "Recharger les lampes", "Recargar luces", "Wczytaj lampy ponownie"});
  TEXT.put("selected_count",new String[]{"Vybraná světla", "Selected lights", "Ausgewählte Lampen", "Lampes sélectionnées", "Luces seleccionadas", "Wybrane lampy"});
  TEXT.put("export_zip",new String[]{"Exportovat diagnostiku do ZIP", "Export diagnostics to ZIP", "Diagnosedaten als ZIP exportieren", "Exporter le diagnostic en ZIP", "Exportar diagnóstico a ZIP", "Eksportuj diagnostykę do ZIP"});
  TEXT.put("air_unused",new String[]{"Air se nepoužívá · Změnit zdroj barev", "Air unused · Change colour source", "Ambilight Air inaktiv · Farbquelle ändern", "Air non utilisé · Changer la source des couleurs", "Air inactivo · Cambiar fuente de color", "Air nieaktywny · Zmień źródło kolorów"});
  TEXT.put("air_unused_help",new String[]{"Barvy se teď načítají přes JointSpace. Zdroj změníte krátkým stiskem OK na tomto tlačítku nebo v nabídce níže.", "JointSpace is the current colour source. To change it, press OK briefly on this button or use the following menu path.", "Die Farben kommen derzeit über JointSpace. Um die Farbquelle zu ändern, drücken Sie auf dieser Schaltfläche kurz OK oder folgen Sie diesem Menüpfad.", "Source actuelle : JointSpace. Pour en changer, sélectionnez ce bouton et appuyez brièvement sur OK, ou suivez ce chemin dans le menu.", "JointSpace es la fuente de color actual. Para cambiarla, pulsa brevemente OK en este botón o sigue esta ruta en el menú.", "Obecne źródło kolorów to JointSpace. Aby je zmienić, naciśnij krótko OK na tym przycisku lub przejdź do poniższej pozycji w menu."});
  TEXT.put("air_required",new String[]{"Spárujte Air", "Pair Air", "Ambilight Air koppeln", "Associer Air", "Vincular Air", "Sparuj Air"});
  TEXT.put("air_help",new String[]{"Air používá virtuální přijímač. Pro Hue nepotřebujete reproduktory ani zapnutou službu zpřístupnění.", "Air uses a virtual receiver. Hue needs no speakers or accessibility service.", "Ambilight Air nutzt einen virtuellen Empfänger. Für die Hue-Synchronisierung benötigen Sie weder Lautsprecher noch die Bedienungshilfe.", "Air utilise un récepteur virtuel. Hue fonctionne sans enceintes ni service d’accessibilité.", "Air usa un receptor virtual. Hue funciona sin altavoces ni servicio de accesibilidad.", "Air używa wirtualnego odbiornika. Hue działa bez głośników i usługi ułatwień dostępu."});
  TEXT.put("air_start_attempt",new String[]{"Pokus %1$d ze %2$d", "Attempt %1$d of %2$d", "Versuch %1$d von %2$d", "Tentative %1$d sur %2$d", "Intento %1$d de %2$d", "Próba %1$d z %2$d"});
  TEXT.put("try_measured",new String[]{"Přepnout na Measured", "Switch to Measured", "Zu \"JointSpace / measured\" wechseln", "Passer à Measured", "Cambiar a Measured", "Przełącz na Measured"});
  TEXT.put("colour_help",new String[]{"Jsou tmavé scény příliš světlé? Zkuste Measured a silnější korekci.", "Dark scenes too bright? Try Measured with stronger correction.", "Dunkle Szenen zu hell? Versuchen Sie „JointSpace / measured“ mit stärkerer Korrektur.", "Scènes sombres trop claires ? Essayez Measured avec une correction plus forte.", "¿Escenas oscuras demasiado claras? Prueba Measured con mayor corrección.", "Ciemne sceny są za jasne? Wypróbuj Measured z mocniejszą korekcją."});
  TEXT.put("colour_air_help",new String[]{"U Air porovnejte stejnou scénu s různými styly Ambilightu.", "For Air, compare the same scene using different Ambilight styles.", "Vergleichen Sie bei Air dieselbe Szene mit verschiedenen Ambilight-Stilen.", "Avec Air, comparez la même scène avec différents styles Ambilight.", "Con Air, compara la misma escena con distintos estilos Ambilight.", "Dla Air porównaj tę samą scenę przy różnych stylach Ambilight."});
  TEXT.put("pin_prompt",new String[]{
   "Do 30 sekund zadejte čtyřmístný PIN. Po čtvrté číslici se odešle automaticky. Okno Philips ponechte otevřené.",
   "Enter the four-digit PIN within 30 seconds. The app submits it after the fourth digit. Keep the Philips prompt open.",
   "Die vierstellige PIN innerhalb von 30 Sekunden eingeben. Die App sendet diese nach der vierten Ziffer. Das Philips-Fenster dabei offen lassen.",
   "Saisissez les quatre chiffres du code PIN sous 30 secondes, sans fermer la fenêtre Philips. Le code est envoyé dès le quatrième chiffre saisi.",
   "Introduce el PIN de cuatro dígitos en 30 segundos. La aplicación lo enviará tras el cuarto dígito. Deja abierta la ventana de Philips.",
   "Wpisz czterocyfrowy PIN w ciągu 30 sekund. Aplikacja wyśle go po wpisaniu czwartej cyfry. Pozostaw okno Philips otwarte."});
  TEXT.put("pin_help",new String[]{
   "Zadejte PIN na TV a nechte okno Philips otevřené. Pokud překáží, otevřete návod pro PC (PowerShell) nebo Mac.",
   "Enter the PIN on your TV with the Philips prompt open. If it blocks input, use the PC (PowerShell) or Mac guide.",
   "Geben Sie die PIN am TV ein. Lassen Sie das Philips-Fenster geöffnet. Blockiert es die Eingabe, nutzen Sie die Anleitung für PC (PowerShell) oder Mac.",
   "Saisissez le code PIN sur le téléviseur en laissant la fenêtre Philips ouverte. Si elle bloque la saisie, consultez le guide PC (PowerShell) ou Mac.",
   "Introduce el PIN en el televisor sin cerrar la ventana de Philips. Si bloquea la entrada, usa la guía para PC (PowerShell) o Mac.",
   "Wpisz PIN na telewizorze bez zamykania okna Philips. Jeśli blokuje wpisywanie, otwórz poradnik dla PC (PowerShell) lub Mac."});
  TEXT.put("pin_ps_steps",new String[]{
   "1. Připojte TV přes ADB a na TV povolte přístup tomuto počítači. Ve složce s adb.exe otevřete PowerShell a spusťte\n%1$s\n2. U své TV ověřte stav „device“. Při více zařízeních vložte před shell volbu -s ID a nahraďte ID údajem z prvního sloupce u TV.\n3. Spusťte tento příkaz na jednom řádku\n%2$s\n4. Až se na PC objeví „TV PIN“, zvolte na TV „%3$s“. Nechte okno Philips otevřené. Do 30 sekund zadejte na PC čtyři číslice a stiskněte Enter. Výsledek ověřte na TV.",
   "1. Connect the TV via ADB and authorise this computer on the TV. Open PowerShell in the folder containing adb.exe and run\n%1$s\n2. Check that your TV is listed as “device”. If several devices are listed, insert -s ID before shell, replacing ID with your TV’s entry in the first column.\n3. Run this command on one line\n%2$s\n4. When “TV PIN” appears on the PC, select “%3$s” on the TV. Keep the Philips prompt open. Enter all four digits on the PC and press Enter within 30 seconds. Check the result on the TV.",
   "1. Verbinden Sie den Fernseher über ADB und erlauben Sie dem PC den Zugriff am TV. Öffnen Sie PowerShell im Ordner mit adb.exe und führen Sie diesen Befehl aus\n%1$s\n2. Der TV muss als „device“ erscheinen. Bei mehreren Geräten fügen Sie vor shell die Option -s ID ein. Ersetzen Sie ID durch den Eintrag Ihres Fernsehers in der ersten Spalte.\n3. Führen Sie diesen Befehl in einer Zeile aus\n%2$s\n4. Sobald „TV PIN“ am PC erscheint, wählen Sie am TV „%3$s“. Lassen Sie das Philips-Fenster geöffnet. Geben Sie die vier Ziffern am PC ein und drücken Sie innerhalb von 30 Sekunden die Eingabetaste. Prüfen Sie das Ergebnis am TV.",
   "1. Connectez-vous au téléviseur via ADB et autorisez-y cet ordinateur. Ouvrez PowerShell dans le dossier contenant adb.exe et exécutez :\n%1$s\n2. Vérifiez que le téléviseur apparaît avec l’état « device ». Si plusieurs appareils sont listés, insérez -s ID avant shell, en remplaçant ID par l’identifiant du téléviseur (première colonne).\n3. Exécutez cette commande sur une seule ligne :\n%2$s\n4. Quand « TV PIN » apparaît sur l’ordinateur, choisissez « %3$s » sur le téléviseur. Laissez la fenêtre Philips ouverte. Saisissez les quatre chiffres sur l’ordinateur et appuyez sur Entrée sous 30 secondes. Vérifiez le résultat sur le téléviseur.",
   "1. Conecta el televisor por ADB y autoriza el PC en el televisor. Abre PowerShell en la carpeta con adb.exe y ejecuta\n%1$s\n2. Comprueba que el televisor aparece como «device». Si hay varios dispositivos, añade -s ID antes de shell y sustituye ID por el identificador del televisor de la primera columna.\n3. Ejecuta este comando en una sola línea\n%2$s\n4. Cuando veas «TV PIN» en el PC, elige «%3$s» en el televisor. Deja abierta la ventana de Philips. Introduce los cuatro dígitos en el PC y pulsa Intro en 30 segundos. Comprueba el resultado en el televisor.",
   "1. Połącz telewizor przez ADB i zezwól na dostęp tego komputera na telewizorze. Otwórz PowerShell w folderze z adb.exe i uruchom\n%1$s\n2. Sprawdź, czy obok telewizora widnieje „device”. Przy kilku urządzeniach wstaw -s ID przed shell. Zastąp ID identyfikatorem telewizora z pierwszej kolumny.\n3. Wykonaj to polecenie w jednym wierszu\n%2$s\n4. Gdy na komputerze pojawi się „TV PIN”, wybierz „%3$s” na telewizorze. Pozostaw okno Philips otwarte. W ciągu 30 sekund wpisz cztery cyfry na komputerze i naciśnij Enter. Sprawdź wynik na telewizorze."});
  TEXT.put("pin_retry_tv",new String[]{
   "Zkusit znovu na TV",
   "Retry on TV",
   "Erneut am Fernseher versuchen",
   "Réessayer sur la TV",
   "Reintentar en TV",
   "Ponów na TV"});
  TEXT.put("pin_pc_guide",new String[]{
   "PC / Mac · ADB",
   "PC / Mac · ADB",
   "PC / Mac · ADB",
   "Guide PC / Mac · ADB",
   "Guía PC / Mac · ADB",
   "PC / Mac · ADB"});
  TEXT.put("pin_start",new String[]{
   "Vyžádat PIN",
   "Request PIN",
   "PIN anfordern",
   "Demander le code PIN",
   "Solicitar PIN",
   "Poproś o PIN"});
  TEXT.put("pin_pc_steps",new String[]{
   "1. Na PC připravte Python 3 a ADB. Připojte TV přes ADB a na TV povolte přístup tomuto počítači.\n2. Stáhněte a rozbalte ZIP z QR kódu. Ve složce obsahující tools otevřete příkazový řádek (na Macu Terminál) a spusťte\npython3 tools/pair_pin.py\n3. Zkontrolujte vybranou TV. Při více zařízeních použijte adb devices a k příkazu přidejte --serial ID s ID vaší TV.\n4. Až skript čeká na zadání, zvolte Vyžádat PIN. Nechte okno Philips otevřené a do 30 sekund zadejte čtyři číslice na PC.",
   "1. Prepare Python 3 and ADB on the PC. Connect to the TV via ADB and authorise this computer on the TV.\n2. Download and extract the ZIP from the QR code. In the folder containing tools, open a command prompt (Terminal on Mac) and run\npython3 tools/pair_pin.py\n3. Check the selected TV. For multiple devices, run adb devices and add --serial ID to the command using your TV’s ID.\n4. When the script is ready, select Request PIN. Keep the Philips prompt open and enter the four digits on the PC within 30 seconds.",
   "1. Installieren Sie Python 3 und ADB auf dem PC. Verbinden Sie den TV über ADB und erlauben Sie dem Computer den Zugriff.\n2. Entpacken Sie das ZIP-Archiv vom QR-Code. Öffnen Sie im Ordner mit dem Unterordner „tools“ die Kommandozeile (am Mac das Terminal) und starten Sie\npython3 tools/pair_pin.py\n3. Bei mehreren Geräten prüfen Sie adb devices und ergänzen den Befehl um --serial ID mit der ID Ihres Fernsehers.\n4. Sobald das Skript bereit ist, wählen Sie „PIN anfordern“. Lassen Sie das Philips-Fenster geöffnet und geben Sie die vier Ziffern innerhalb von 30 Sekunden am PC ein.",
   "1. Installez Python 3 et ADB sur l’ordinateur. Connectez-vous au téléviseur via ADB et autorisez-y cet ordinateur.\n2. Téléchargez et décompressez le ZIP du code QR. Dans le dossier contenant tools, ouvrez une fenêtre de commande (Terminal sur Mac) et exécutez :\npython3 tools/pair_pin.py\n3. Vérifiez le téléviseur sélectionné. Si plusieurs appareils sont connectés, exécutez adb devices, puis ajoutez --serial ID à la commande, en remplaçant ID par l’identifiant du téléviseur.\n4. Quand le script est prêt, choisissez « Demander le code PIN ». Laissez la fenêtre Philips ouverte et saisissez les quatre chiffres sur l’ordinateur sous 30 secondes.",
   "1. Instala Python 3 y ADB en el PC. Conecta el televisor por ADB y autoriza el PC en el televisor.\n2. Descarga y descomprime el ZIP del código QR. En la carpeta que contiene tools, abre la línea de comandos (Terminal en Mac) y ejecuta\npython3 tools/pair_pin.py\n3. Comprueba el televisor. Si hay varios dispositivos, ejecuta adb devices y añade --serial ID al comando con el ID del televisor.\n4. Cuando el script esté listo, elige Solicitar PIN. Deja abierta la ventana de Philips e introduce los cuatro dígitos en el PC en 30 segundos.",
   "1. Przygotuj Python 3 i ADB na komputerze. Połącz telewizor przez ADB i zezwól na dostęp tego komputera na telewizorze.\n2. Pobierz i rozpakuj ZIP z kodu QR. W folderze zawierającym katalog tools otwórz wiersz poleceń (Terminal na Macu) i uruchom\npython3 tools/pair_pin.py\n3. Sprawdź wybrany telewizor. Przy kilku urządzeniach uruchom adb devices i dopisz do polecenia --serial ID, podając ID telewizora.\n4. Gdy skrypt będzie gotowy, wybierz Poproś o PIN. Zostaw okno Philips otwarte i w ciągu 30 sekund wpisz cztery cyfry na komputerze."});
  TEXT.put("pin_pc",new String[]{"Zadejte PIN na PC do 30 sekund.", "Enter the PIN on your PC within 30 seconds.", "PIN innerhalb von 30 Sekunden am PC eingeben.", "Saisissez le PIN sur l’ordinateur sous 30 secondes.", "Introduzca el PIN en el PC en 30 segundos.", "Wpisz PIN na PC w ciągu 30 sekund."});
  TEXT.put("pin_timeout",new String[]{"Relace PIN skončila. Vyžádejte nový PIN.", "PIN session ended. Request a new PIN.", "PIN-Sitzung beendet. Neue PIN anfordern.", "Session terminée. Demandez un nouveau PIN.", "Sesión finalizada. Solicite otro PIN.", "Sesja zakończona. Poproś o nowy PIN."});
  TEXT.put("pin_rejected",new String[]{"TV zamítla PIN. Zkuste nový PIN s otevřeným oknem Philips.", "TV rejected the PIN. Retry with a new PIN and keep the prompt open.", "Der Fernseher hat die PIN abgelehnt. Fordern Sie eine neue PIN an und lassen Sie das Philips-Fenster geöffnet.", "PIN refusé. Réessayez avec un nouveau PIN sans fermer la fenêtre.", "PIN rechazado. Use otro PIN sin cerrar la ventana.", "TV odrzucił PIN. Użyj nowego PIN bez zamykania okna."});
  TEXT.put("pin_verify",new String[]{"PIN přijat, ověření TV API selhalo.", "PIN accepted, TV API verification failed.", "PIN akzeptiert, TV-API-Prüfung fehlgeschlagen.", "PIN accepté, vérification de l’API TV impossible.", "PIN aceptado, falló la verificación de la API de TV.", "PIN przyjęty, błąd weryfikacji API TV."});
  TEXT.put("pin_store",new String[]{"Párování se nepodařilo uložit.", "Could not save pairing.", "Kopplung konnte nicht gespeichert werden.", "Association non enregistrée.", "No se guardó la vinculación.", "Nie zapisano parowania."});
  TEXT.put("resolve_error",new String[]{"Můstek byl nalezen bez použitelné adresy. Zadejte IPv4.", "Bridge found without a usable address. Enter IPv4.", "Hue-Bridge ohne nutzbare Adresse gefunden. IPv4 eingeben.", "Pont trouvé sans adresse utilisable. Saisissez son adresse IPv4.", "Puente sin dirección válida. Introduzca IPv4.", "Znaleziono mostek bez dostępnego adresu. Wpisz IPv4."});
  TEXT.put("no_mdns",new String[]{"Můstek nebyl nalezen. Zkontrolujte síť nebo zadejte IP ručně.", "No Bridge found. Check the network or enter IP manually.", "Keine Hue-Bridge gefunden. Netzwerk prüfen oder IP eingeben.", "Aucun pont détecté. Vérifiez le réseau ou saisissez l’adresse IP.", "No se encontró el puente. Revise la red o introduzca la IP.", "Nie znaleziono mostka. Sprawdź sieć lub wpisz IP."});
  TEXT.put("native_stop_step",new String[]{"Native · Ukončení předchozího přenosu", "Native · Stop previous stream", "Nativer Modus · Vorherigen Stream beenden", "Natif · Arrêt du flux précédent", "Nativo · Detener transmisión anterior", "Natywny · Zatrzymanie transmisji"});
  TEXT.put("native_bridge_step",new String[]{"Native · Zápis můstku", "Native · Save Bridge", "Nativer Modus · Hue-Bridge speichern", "Natif · Enregistrement du pont", "Nativo · Guardar puente", "Natywny · Zapis mostka"});
  TEXT.put("native_lamps_step",new String[]{"Native · Zápis a ověření světel", "Native · Save and verify lights", "Nativer Modus · Lampen speichern und prüfen", "Natif · Enregistrement et vérification des lampes", "Nativo · Guardar y verificar luces", "Natywny · Zapis i weryfikacja lamp"});
  TEXT.put("native_start_step",new String[]{"Native · Spuštění a kontrola stavu", "Native · Start and check status", "Nativer Modus · Start und Statusprüfung", "Natif · Démarrage et vérification", "Nativo · Iniciar y verificar estado", "Natywny · Start i kontrola stanu"});
  TEXT.put("native_store_step",new String[]{"Native · Uložení profilu", "Native · Save profile", "Nativer Modus · Profil speichern", "Natif · Enregistrement du profil", "Nativo · Guardar perfil", "Natywny · Zapis profilu"});
  TEXT.put("native_wait",new String[]{
   "Spouštím nativní synchronizaci. Vyčkejte prosím alespoň 30 sekund.",
   "Starting native sync. Please allow at least 30 seconds.",
   "Native Synchronisierung wird gestartet. Bitte warten Sie mindestens 30 Sekunden.",
   "Démarrage de la synchronisation native. Veuillez patienter au moins 30 secondes.",
   "Iniciando la sincronización nativa. Espere al menos 30 segundos.",
   "Uruchamianie synchronizacji natywnej. Poczekaj co najmniej 30 sekund."});
  TEXT.put("native_reconnecting",new String[]{
   "Spojení s Hue Bridge bylo přerušeno. Obnovuji synchronizaci…",
   "Lost connection to the Hue Bridge. Restoring sync automatically…",
   "Verbindung zur Hue-Bridge unterbrochen. Die Synchronisierung wird automatisch wiederhergestellt …",
   "Connexion au pont Hue interrompue. Rétablissement automatique de la synchronisation…",
   "Se perdió la conexión con el Hue Bridge. Restableciendo la sincronización automáticamente…",
   "Utracono połączenie z mostkiem Hue. Automatyczne przywracanie synchronizacji…"});
  TEXT.put("native_reaction",new String[]{
   "Světlům může trvat několik sekund, než zareagují.",
   "The lights may take a few seconds to respond.",
   "Es kann noch einige Sekunden dauern, bis die Lampen reagieren.",
   "Les lampes peuvent mettre quelques secondes à réagir.",
   "Las luces pueden tardar unos segundos en responder.",
   "Lampy mogą zareagować po kilku sekundach."});
  TEXT.put("native_retry_hint",new String[]{
   "Služba Philips zatím nepotvrdila synchronizaci. Můžete ji zkusit spustit znovu.",
   "Philips hasn’t confirmed sync yet. You can try starting it again.",
   "Der Philips-Dienst hat die Synchronisierung noch nicht bestätigt. Sie können es erneut versuchen.",
   "Le service Philips n’a pas encore confirmé la synchronisation. Vous pouvez réessayer.",
   "El servicio Philips aún no ha confirmado la sincronización. Puede volver a intentarlo.",
   "Usługa Philips nie potwierdziła jeszcze synchronizacji. Możesz spróbować ponownie."});
  TEXT.put("native_selection_saved",new String[]{"Výběr světel byl uložen.","Light selection saved.","Lampenauswahl gespeichert.","Sélection des lampes enregistrée.","Selección de luces guardada.","Zapisano wybór lamp."});
  TEXT.put("hs_off_pending",new String[]{
   "Zhasnutému světlu nelze vrátit původní odstín a sytost. Pokud chcete obnovu dokončit, světlo zapněte a zkuste to znovu. Pak opět zhasne.",
   "This light is off. To restore its original hue and saturation, turn it on and retry. It will switch off again afterwards.",
   "Diese Lampe ist aus. Schalten Sie sie ein und versuchen Sie es erneut, um den ursprünglichen Farbton und die Sättigung wiederherzustellen. Danach geht sie wieder aus.",
   "Cette lampe est éteinte. Pour restaurer sa teinte et sa saturation d’origine, allumez-la et réessayez. Elle s’éteindra ensuite.",
   "Esta luz está apagada. Enciéndela y vuelve a intentarlo para recuperar el tono y la saturación. Después se apagará de nuevo.",
   "Lampa jest wyłączona. Włącz ją i spróbuj ponownie, aby przywrócić odcień i nasycenie. Potem lampa zgaśnie."});
  TEXT.put("snapshot_unsupported",new String[]{
   "Stav tohoto světla nelze bezpečně obnovit. V aplikaci Hue vypněte efekty a nastavte stálou barvu. Pak spusťte synchronizaci znovu.",
   "This light’s current state cannot be restored safely. In Hue, stop any effects and pick a solid colour. Then start sync again.",
   "Der Zustand dieser Lampe kann nicht sicher wiederhergestellt werden. Beenden Sie in der Philips Hue-App alle Effekte und wählen Sie eine statische Farbe. Starten Sie dann die Synchronisierung erneut.",
   "L’état actuel de cette lampe ne pourra pas être restauré correctement. Dans l’application Hue, arrêtez les effets et choisissez une couleur fixe, puis relancez la synchronisation.",
   "No se puede restaurar esta luz de forma segura. Detén los efectos y selecciona un color fijo en Hue. Vuelve a iniciar la sincronización.",
   "Nie można bezpiecznie przywrócić stanu tej lampy. W Hue wyłącz efekty i wybierz stały kolor. Uruchom synchronizację ponownie."});
  TEXT.put("edit_native_only",new String[]{
   "Můstek je ověřený. Můžete uložit světla, jejich umístění a jas. Spuštění vyžaduje ověření párování TV.",
   "Bridge verified. You can save lights, positions and brightness. Starting sync requires a verified TV pairing.",
   "Hue-Bridge überprüft. Sie können Lampen, Positionen und Helligkeit speichern. Für den Start muss die Kopplung des Fernsehers bestätigt sein.",
   "Pont vérifié. Vous pouvez enregistrer les lampes, leur position et leur luminosité. Pour démarrer la synchronisation, l’association du téléviseur avec le pont doit être vérifiée.",
   "Puente verificado. Puedes guardar las luces, sus posiciones y el brillo. Para iniciar la sincronización hay que verificar la vinculación del TV.",
   "Mostek zweryfikowany. Możesz zapisać lampy, położenie i jasność. Uruchomienie wymaga potwierdzenia parowania telewizora."});
  TEXT.put("saved_native_only",new String[]{
   "Světla uložena. Párování se nezměnilo. Spojení služby Philips s můstkem se nepodařilo ověřit. Před spuštěním ho zkontrolujte v nabídce Ambilight + Hue na TV.",
   "Lights saved. Pairing is unchanged. The Philips service’s connection to the Bridge is unconfirmed. Check it in the TV’s Ambilight + Hue menu before starting.",
   "Lampeneinstellungen gespeichert. Die Kopplung bleibt unverändert. Die Verbindung des Philips-Dienstes zur Hue-Bridge ist unbestätigt. Prüfen Sie sie vor dem Start im TV-Menü „Ambilight + Hue“.",
   "Lampes enregistrées. Association inchangée. La connexion du service Philips au pont reste à confirmer. Vérifiez-la dans le menu Ambilight + Hue du téléviseur avant le démarrage.",
   "Lámparas guardadas. Vinculación sin cambios. No se pudo confirmar la conexión del servicio Philips con el puente. Compruébala en Ambilight + Hue del televisor antes de iniciar.",
   "Zapisano lampy bez zmiany parowania. Nie potwierdzono połączenia usługi Philips z mostkiem. Sprawdź je w menu Ambilight + Hue telewizora przed uruchomieniem."});
  TEXT.put("native_tv_pairing",new String[]{
   "Můstek je ověřený. Zkontrolujte párování v nabídce Ambilight + Hue televizoru. Pokud už funguje, pošlete diagnostiku bez nového párování.",
   "Bridge verified. Check pairing in the TV’s Ambilight + Hue menu. If it already works, send diagnostics without pairing again.",
   "Hue-Bridge überprüft. Prüfen Sie die Kopplung im Menü „Ambilight + Hue“ des Fernsehers. Funktioniert sie, senden Sie die Diagnosedaten, ohne die Geräte erneut zu koppeln.",
   "Pont vérifié. Vérifiez l’association dans le menu Ambilight + Hue du téléviseur. Si elle fonctionne, envoyez le diagnostic sans refaire l’association.",
   "Puente verificado. Comprueba la vinculación en Ambilight + Hue del TV. Si funciona, envía el diagnóstico sin volver a vincular.",
   "Mostek zweryfikowany. Sprawdź parowanie w menu Ambilight + Hue telewizora. Jeśli działa, wyślij diagnostykę bez ponownego parowania."});
  TEXT.put("native_registration_unknown",new String[]{
   "Můstek je ověřený, ale nepotvrdil registraci TV. Zkuste to znovu. Pokud problém trvá, exportujte diagnostiku v pokročilém nastavení.",
   "Bridge verified, but TV registration could not be confirmed. Retry. If this continues, export diagnostics in Advanced settings.",
   "Hue-Bridge überprüft. Die Registrierung des Fernsehers konnte nicht bestätigt werden. Versuchen Sie es erneut oder exportieren Sie die Diagnosedaten unter „Erweiterte Einstellungen“.",
   "Pont vérifié, mais enregistrement du téléviseur non confirmé. Réessayez. Si le problème persiste, exportez le diagnostic depuis les paramètres avancés.",
   "Puente verificado. No se pudo confirmar el registro del TV. Vuelve a intentarlo o exporta el diagnóstico en los ajustes avanzados.",
   "Mostek zweryfikowany. Nie udało się potwierdzić rejestracji telewizora. Spróbuj ponownie lub wyeksportuj diagnostykę w ustawieniach zaawansowanych."});
  TEXT.put("native_verify",new String[]{
   "Můstek se nepodařilo ověřit. V nastavení můstku znovu načtěte kompatibilní světla.",
   "Couldn’t verify the Bridge. Open Bridge settings and reload compatible lights.",
   "Die Hue-Bridge konnte nicht überprüft werden. Hue-Bridge-Einstellungen öffnen und kompatible Lampen erneut laden.",
   "Impossible de vérifier le pont. Rechargez les lampes compatibles dans les réglages du pont.",
   "No se pudo verificar el puente. Vuelve a cargar las luces compatibles en los ajustes del puente.",
   "Nie udało się zweryfikować mostka. W ustawieniach mostka wczytaj ponownie zgodne lampy."});
  TEXT.put("native_configure",new String[]{
   "Nejprve vyberte můstek a uložte alespoň jedno světlo.",
   "Select a Bridge and save at least one light first.",
   "Wählen Sie zuerst eine Hue-Bridge aus und speichern Sie mindestens eine Lampe.",
   "Sélectionnez d’abord un pont et enregistrez au moins une lampe.",
   "Elige un puente y guarda al menos una luz.",
   "Wybierz mostek i zapisz co najmniej jedną lampę."});
  TEXT.put("native_status_wait",new String[]{
   "Čekám na potvrzení stavu synchronizace z TV.",
   "Waiting for the TV to confirm the sync status.",
   "Die Bestätigung des Synchronisierungsstatus durch den Fernseher steht noch aus.",
   "En attente de la confirmation de la synchronisation par le téléviseur.",
   "Esperando que el televisor confirme el estado de sincronización.",
   "Oczekiwanie na potwierdzenie stanu synchronizacji przez telewizor."});
  TEXT.put("native_pair_tv",new String[]{
   "Nejprve spárujte aplikaci s TV.",
   "Pair the app with the TV first.",
   "Koppeln Sie zuerst die App mit dem Fernseher.",
   "Associez d’abord l’application au téléviseur.",
   "Primero vincula la aplicación con el televisor.",
   "Najpierw sparuj aplikację z telewizorem."});
  TEXT.put("native_recovery",new String[]{
   "Nejprve dokončete obnovu nastavení můstku.",
   "Finish restoring the Bridge settings first.",
   "Schließen Sie zuerst die Wiederherstellung der Hue-Bridge-Einstellungen ab.",
   "Terminez d’abord la restauration des réglages du pont.",
   "Primero termina de restaurar los ajustes del puente.",
   "Najpierw zakończ przywracanie ustawień mostka."});
  TEXT.put("native_busy",new String[]{
   "Nejprve zastavte přímou synchronizaci a počkejte na dokončení obnovy.",
   "Stop Direct Sync and wait for recovery to finish.",
   "Beenden Sie die direkte Synchronisierung und warten Sie, bis die Wiederherstellung abgeschlossen ist.",
   "Arrêtez la synchronisation directe et attendez la fin de la restauration.",
   "Detén la sincronización directa y espera a que termine la restauración.",
   "Zatrzymaj synchronizację bezpośrednią i poczekaj na zakończenie przywracania."});
  TEXT.put("edit_native_lamps",new String[]{
   "TV a aplikace používají stejný Hue Bridge V2. Uloží se pouze nastavení světel. Nativní synchronizace zůstane vypnutá.",
   "The TV and app use the same Hue Bridge V2. Only light settings will be saved. Native sync will stay off.",
   "Fernseher und App verwenden dieselbe Hue-Bridge V2. Nur die Lampeneinstellungen werden gespeichert. Die native Synchronisierung bleibt ausgeschaltet.",
   "Le téléviseur et l’application utilisent le même pont Hue V2. Seuls les réglages des lampes seront enregistrés. La synchronisation native restera désactivée.",
   "El televisor y la aplicación usan el mismo Hue Bridge V2. Solo se guardarán los ajustes de las luces. La sincronización nativa seguirá desactivada.",
   "Telewizor i aplikacja używają tego samego mostka Hue V2. Zostaną zapisane tylko ustawienia świateł. Synchronizacja natywna pozostanie wyłączona."});
  TEXT.put("native_discovery",new String[]{
   "Služba Philips se může při hledání V2 zaseknout na jiném můstku. Aplikace proto nativní synchronizaci nespustila.",
   "The Philips service can stall on another Bridge while looking for V2. The app skipped native sync.",
   "Bei der Suche nach einer Hue-Bridge V2 kann der Philips-Dienst an einer anderen Hue-Bridge hängen bleiben. Die App hat die native Synchronisierung daher nicht gestartet.",
   "Lors de la recherche du pont V2, le service Philips peut rester bloqué sur un autre pont. L’application n’a donc pas lancé la synchronisation native.",
   "El servicio Philips puede bloquearse en otro puente al buscar V2. La aplicación no inició la sincronización nativa.",
   "Podczas wyszukiwania V2 usługa Philips może się zatrzymać na innym mostku. Aplikacja nie uruchomiła synchronizacji natywnej."});
  TEXT.put("native_v2_help",new String[]{
   "Po restartu Androidu nebo služby Philips může být nutné znovu ověřit V2. Oba můstky můžete nechat připojené.\n\n1. Zvolte „Přímá synchronizace“.\n2. Zkontrolujte vybraný můstek (V2 nebo Pro), oblast a světla.\n3. Spusťte synchronizaci. Nativní párování zůstane uložené.",
   "After Android or the Philips service restarts, the TV may need to verify V2 again. You can leave both Bridges connected.\n\n1. Choose “Direct synchronization”.\n2. Check the selected Bridge (V2 or Pro), area and lights.\n3. Start synchronization. Your native pairing stays saved.",
   "Nach einem Neustart von Android oder des Philips-Dienstes muss die TV-Verbindung zur Hue-Bridge V2 eventuell erneut geprüft werden. Beide Bridges können verbunden bleiben.\n\n1. Wählen Sie „Direkte Synchronisierung“.\n2. Prüfen Sie die gewählte Hue-Bridge (V2 oder Pro), den Hue-Entertainment-Bereich und die Lampen.\n3. Starten Sie die Synchronisierung. Die native Kopplung bleibt gespeichert.",
   "Après un redémarrage d’Android ou du service Philips, le téléviseur doit parfois vérifier à nouveau le pont V2. Vous pouvez laisser les deux ponts connectés.\n\n1. Choisissez « Synchronisation directe ».\n2. Vérifiez le pont sélectionné (pont V2 ou Bridge Pro), la zone de divertissement et les lampes.\n3. Lancez la synchronisation. L’association en mode natif reste enregistrée.",
   "Tras reiniciar Android o el servicio de Philips, puede ser necesario volver a verificar el V2. Puedes dejar ambos puentes conectados.\n\n1. Elige «Sincronización directa».\n2. Comprueba el puente seleccionado (V2 o Pro), la zona y las luces.\n3. Inicia la sincronización. Se conserva el emparejamiento nativo.",
   "Po ponownym uruchomieniu Androida lub usługi Philips może być konieczna ponowna weryfikacja mostka V2. Oba mostki mogą pozostać podłączone.\n\n1. Wybierz „Synchronizacja bezpośrednia”.\n2. Sprawdź wybrany mostek (V2 lub Pro), strefę i światła.\n3. Uruchom synchronizację. Parowanie w trybie natywnym zostanie zachowane."});
  TEXT.put("native_boot_blocked",new String[]{
   "Po restartu aplikace přeskočila spuštění V2. Otevřete nativní režim.",
   "The app skipped V2 after restart. Open Native Mode for details.",
   "Hue-Bridge V2 wurde nach dem Neustart nicht gestartet. Details dazu sind im Nativen Modus zu finden.",
   "Après le redémarrage, l’application a ignoré le pont V2. Ouvrez le mode natif pour en savoir plus.",
   "V2 no se inició tras el reinicio. Abre el modo nativo.",
   "Po restarcie pominięto V2. Otwórz tryb natywny."});
  TEXT.put("native_boot_hint",new String[]{
   "Po restartu aplikace přeskočila spuštění V2 kvůli jinému můstku. Vypněte synchronizaci. Pro postup podržte OK.",
   "The app skipped V2 after restart because of another Bridge. Turn sync off. Hold OK for instructions.",
   "Die App hat die Hue-Bridge V2 nach dem Neustart wegen einer anderen Bridge nicht gestartet. Bitte Synchronisierung ausschalten. Für Hilfe OK gedrückt halten.",
   "Après le redémarrage, l’application a ignoré le pont V2 à cause d’un autre pont. Désactivez la synchronisation. Maintenez OK pour obtenir de l’aide.",
   "La aplicación omitió V2 tras el reinicio por otro puente. Desactiva la sincronización. Mantén pulsado OK para ver los pasos.",
   "Po restarcie aplikacja pominęła V2 z powodu innego mostka. Wyłącz synchronizację. Przytrzymaj OK, aby zobaczyć instrukcje."});
  TEXT.put("native_dynamic",new String[]{
   "Na vybraném světle běží dynamická scéna Hue. V aplikaci Hue ji zastavte nebo nastavte statickou barvu a spusťte nativní synchronizaci znovu.",
   "A selected light is playing a dynamic Hue scene. Stop the scene or set a static colour in the Hue app, then start native sync again.",
   "Eine ausgewählte Lampe spielt eine dynamische Hue-Szene ab. Szene bitte beenden oder in der Philips Hue-App eine statische Farbe wählen. Dann die native Synchronisierung erneut starten.",
   "Une lampe sélectionnée utilise une scène Hue dynamique. Arrêtez la scène ou choisissez une couleur fixe dans l’application Hue, puis relancez la synchronisation native.",
   "Una luz seleccionada reproduce una escena dinámica de Hue. Detén la escena o elige un color fijo en la aplicación Hue y vuelve a iniciar la sincronización nativa.",
   "Na wybranej lampie działa dynamiczna scena Hue. Zatrzymaj ją lub ustaw stały kolor w aplikacji Hue i ponownie uruchom synchronizację natywną."});
  TEXT.put("native_v2_title",new String[]{
   "Nativní režim s V2 a Bridge Pro",
   "Native Mode with V2 and Bridge Pro",
   "Nativer Modus mit V2 und Bridge Pro im selben Netzwerk",
   "Mode natif avec un pont V2 et un Bridge Pro",
   "Modo nativo con V2 y Bridge Pro",
   "Tryb natywny z V2 i Bridge Pro"});
  TEXT.put("root_title",new String[]{"Funkce root", "Root features", "Root-Funktionen", "Fonctions root", "Funciones root", "Funkcje root"});
  TEXT.put("root_enable",new String[]{"Ověřovat přístup root při spuštění", "Check root access on launch", "Root-Zugriff beim Start prüfen", "Vérifier l’accès root au démarrage", "Comprobar el acceso root al iniciar", "Sprawdzaj dostęp root przy uruchomieniu"});
  TEXT.put("root_read_philips",new String[]{"Číst stav Philips přes root pro Direct Sync (OLED909)","Read Philips status with root for Direct Sync (OLED909)","Philips-Status für Direct Sync mit Root lesen (OLED909)","Lire l’état Philips avec root pour la synchronisation directe (OLED909)","Leer el estado Philips con root para Direct Sync (OLED909)","Odczyt stanu Philips przez root dla Direct Sync (OLED909)"});
  TEXT.put("root_optional_pair",new String[]{"Párování TV je pro Air volitelné","TV pairing optional for Air","TV-Kopplung für Air optional","Association du téléviseur facultative pour Air","Vinculación de TV opcional para Air","Parowanie TV opcjonalne dla Air"});
  TEXT.put("root_lounge",new String[]{"Dočasně povolit síť pro Hue při Lounge Light","Temporarily allow Hue network access during Lounge Light","Netzwerkzugriff für Hue bei Lounge Light vorübergehend erlauben","Autoriser temporairement le réseau pour Hue en mode Lounge Light","Permitir temporalmente la red para Hue durante Lounge Light","Tymczasowo zezwalaj Hue na dostęp do sieci w trybie Lounge Light"});
  TEXT.put("root_lounge_help",new String[]{"Vyžaduje root a zapnutou volbu Lounge u Air. Výjimka platí jen pro tuto aplikaci, obnovuje se během Lounge a vyprší do dvou minut. Může zvýšit spotřebu.","Requires root and Lounge enabled under Air. Only this app gets a temporary exception. It renews during Lounge, expires within two minutes and may increase standby power use.","Erfordert Root und aktiviertes Lounge Light unter Air. Die Ausnahme gilt nur für diese App, wird bei Lounge Light erneuert und läuft nach spätestens zwei Minuten ab. Der Stromverbrauch kann steigen.","Nécessite l’accès root et l’activation de Lounge Light sous Air. Seule cette application bénéficie de l’exception temporaire, renouvelée pendant Lounge Light et valable deux minutes au maximum. La consommation en veille peut augmenter.","Requiere root y Lounge Light en Air. La excepción solo se aplica a esta app, se renueva en Lounge y caduca en dos minutos. Puede aumentar el consumo.","Wymaga roota i włączenia Lounge Light w Air. Wyjątek tylko dla tej aplikacji odnawia się podczas Lounge i wygasa w ciągu dwóch minut. Może zwiększyć zużycie energii."});
  TEXT.put("native_restarting",new String[]{"Restartuji synchronizaci V2…","Restarting V2 sync…","V2-Synchronisierung wird neu gestartet …","Redémarrage de la synchronisation avec le pont V2…","Reiniciando la sincronización V2…","Ponowne uruchamianie synchronizacji V2…"});
  TEXT.put("native_off",new String[]{"Nativní synchronizace je vypnutá.","Native sync is off.","Native Synchronisierung ist ausgeschaltet.","Synchronisation native désactivée.","Sincronización nativa desactivada.","Synchronizacja natywna wyłączona."});
  TEXT.put("native_read_error",new String[]{"Nelze zjistit stav přepínače synchronizace na TV.","Unable to read the TV’s sync switch.","Der Synchronisierungsschalter des Fernsehers konnte nicht abgefragt werden.","Impossible de lire l’état de la synchronisation sur le téléviseur.","No se puede consultar el estado de sincronización del televisor.","Nie można odczytać stanu przełącznika synchronizacji telewizora."});
  TEXT.put("native_retry_start",new String[]{"Znovu spustit synchronizaci V2","Restart V2 sync","Hue-Bridge V2-Synchronisierung erneut starten","Réessayer la synchronisation avec le pont V2","Reintentar sincronización V2","Ponów synchronizację V2"});
  TEXT.put("native_unconfirmed",new String[]{"Zapnutí uloženo. Služba Philips zatím nehlásí aktivní synchronizaci.","Switch is on. The Philips service has not confirmed sync yet.","Eingeschaltet. Der Philips-Dienst meldet noch keine aktive Synchronisierung.","Synchronisation activée, mais pas encore confirmée par le service Philips.","Activado. El servicio Philips aún no confirma la sincronización.","Włączono. Usługa Philips nie potwierdziła jeszcze synchronizacji."});
  TEXT.put("root_check",new String[]{"Ověřit přístup root", "Check root access", "Root-Zugriff prüfen", "Vérifier l’accès root", "Comprobar acceso root", "Sprawdź dostęp root"});
  TEXT.put("root_unchecked",new String[]{"Nalezeno su · přístup neověřen", "su found · access unchecked", "su gefunden · Zugriff ungeprüft", "su trouvé · accès non vérifié", "su encontrado · acceso sin verificar", "Wykryto su · dostęp niesprawdzony"});
  TEXT.put("root_missing",new String[]{"Příkaz su není dostupný", "su unavailable", "su nicht verfügbar", "su indisponible", "su no disponible", "su niedostępne"});
  TEXT.put("root_granted",new String[]{"Přístup root ověřen", "Root access verified", "Root-Zugriff bestätigt", "Accès root confirmé", "Acceso root verificado", "Potwierdzono dostęp root"});
  TEXT.put("root_checking",new String[]{"Ověřuji…", "Checking…", "Prüfung läuft…", "Vérification…", "Comprobando…", "Sprawdzanie…"});
  TEXT.put("root_timeout",new String[]{"Ověření root vypršelo", "Root check timed out", "Zeitlimit für Root-Prüfung erreicht", "Délai de vérification root dépassé", "Tiempo de comprobación agotado", "Upłynął czas sprawdzania root"});
  TEXT.put("root_denied",new String[]{"Root nedostupný. V Magisku 31.1 povolte aplikaci v Superuser → Grant Superuser.", "Root unavailable. In Magisk 31.1, allow the app under Superuser → Grant Superuser.", "Kein Root-Zugriff. App in Magisk 31.1 unter Superuser → Grant Superuser zulassen.", "Accès root indisponible. Dans Magisk 31.1, autorisez l’application sous Superuser → Grant Superuser.", "Sin acceso root. En Magisk 31.1, permita la app en Superuser → Grant Superuser.", "Brak dostępu root. W Magisk 31.1 zezwól aplikacji w Superuser → Grant Superuser."});
  TEXT.put("root_confirmed",new String[]{"modul potvrzen", "module confirmed", "Modul bestätigt", "module confirmé", "módulo confirmado", "moduł potwierdzony"});
  TEXT.put("root_unknown",new String[]{"modul nepotvrzen", "module unconfirmed", "Modul nicht bestätigt", "module non confirmé", "módulo sin confirmar", "moduł niepotwierdzony"});
  TEXT.put("root_not_selected",new String[]{"Pro není vybraný v nativním režimu", "Pro not selected in Native Mode", "Pro im nativen Modus nicht ausgewählt", "Bridge Pro non sélectionné en mode natif", "Pro sin seleccionar en modo nativo", "Pro nie wybrano w trybie natywnym"});
  TEXT.put("root_notifications",new String[]{"Oznámení Google TV", "Google TV notifications", "Google TV-Benachrichtigungen", "Notifications Google TV", "Notificaciones de Google TV", "Powiadomienia Google TV"});
  TEXT.put("root_help",new String[]{"Pokud při sledování vyskakují hlášky o rootu, v Magisku otevřete SuperUser a vyberte název Ambilight + Hue. Vypněte pouze Oznámení. Přístup root i Protokol ponechte zapnuté.\n\nV Magisku 31.1 povolte Ambilight + Hue (local.tv.hue) přes SuperUser → Grant Superuser. Vraťte se do aplikace a ověřte přístup. Kontrola při spuštění je volitelná. Oba moduly lze ověřit i bez rootu.", "If root messages interrupt playback, open SuperUser in Magisk and select the name Ambilight + Hue. Turn off Notifications only. Leave root access and Logging enabled.\n\nIn Magisk 31.1, grant Ambilight + Hue (local.tv.hue) access under SuperUser → Grant Superuser. Return to the app and check access. Checking at startup is optional. Both modules can be checked without root.", "Bei Root-Meldungen während der Wiedergabe öffnen Sie in Magisk SuperUser und wählen Sie den Namen Ambilight + Hue. Schalten Sie nur Benachrichtigungen aus. Lassen Sie Root-Zugriff und Protokollierung aktiviert.\n\nErlauben Sie Ambilight + Hue (local.tv.hue) in Magisk 31.1 unter SuperUser → Grant Superuser. Prüfen Sie danach den Zugriff in der App. Die Prüfung beim Start ist optional. Beide Module lassen sich auch ohne Root prüfen.", "Si des messages root apparaissent pendant la lecture, ouvrez SuperUser dans Magisk et sélectionnez le nom Ambilight + Hue. Désactivez uniquement les notifications. Gardez l’accès root et la journalisation activés.\n\nDans Magisk 31.1, autorisez Ambilight + Hue (local.tv.hue) via SuperUser → Grant Superuser. Revenez dans l’application et vérifiez l’accès. La vérification au démarrage est facultative. Les deux modules peuvent être vérifiés sans root.", "Si aparecen avisos de root durante la reproducción, abra SuperUser en Magisk y seleccione el nombre Ambilight + Hue. Desactive solo las notificaciones. Mantenga activados el acceso root y el registro.\n\nEn Magisk 31.1, permita el acceso a Ambilight + Hue (local.tv.hue) en SuperUser → Grant Superuser. Vuelva a la aplicación y compruebe el acceso. La comprobación al inicio es opcional. Ambos módulos se pueden comprobar sin root.", "Jeśli podczas odtwarzania pojawiają się komunikaty o dostępie root, otwórz SuperUser w Magisk i wybierz nazwę Ambilight + Hue. Wyłącz tylko powiadomienia. Pozostaw włączone uprawnienia root i rejestrowanie.\n\nW Magisk 31.1 zezwól aplikacji Ambilight + Hue (local.tv.hue) na dostęp w SuperUser → Grant Superuser. Wróć do aplikacji i sprawdź dostęp. Kontrola przy uruchomieniu jest opcjonalna. Oba moduły można sprawdzić bez roota."});
  TEXT.put("native_start",new String[]{"Spustit nativní synchronizaci · %s", "Start native sync · %s", "Native Synchronisierung starten · %s", "Démarrer la synchronisation native · %s", "Iniciar sincronización nativa · %s", "Uruchom synchronizację natywną · %s"});
  TEXT.put("switch_save",new String[]{"Uložit a přepnout můstek","Save and switch Bridge","Speichern und Bridge wechseln","Enregistrer et changer de pont","Guardar y cambiar de puente","Zapisz i zmień mostek"});
  TEXT.put("switch_select",new String[]{"Vyberte světla a nastavte polohu a jas. Po změně můstku zůstane synchronizace vypnutá. Spusťte ji v hlavní nabídce nativního režimu.","Select lights and set their position and brightness. Sync stays off when you switch Bridges. Start it from the Native Mode menu.","Lampen auswählen und Position und Helligkeit einstellen. Nach dem Bridge-Wechsel bleibt die Synchronisierung aus. Starten Sie sie im Hauptmenü des nativen Modus.","Choisissez les lampes, leur position et leur luminosité. Après le changement de pont, démarrez la synchronisation dans le menu du mode natif.","Elige las luces, su posición y brillo. La sincronización queda apagada al cambiar de puente. Iníciala desde el menú del modo nativo.","Wybierz lampy, ustaw położenie i jasność. Po zmianie mostka synchronizacja pozostaje wyłączona. Włącz ją w menu trybu natywnego."});
  TEXT.put("native_restore_error",new String[]{"Nepodařilo se ověřit obnovení světel. Zkontrolujte je v aplikaci Hue.","Light restoration could not be verified. Check the lights in the Hue app.","Wiederherstellung nicht bestätigt. Bitte prüfen Sie die Lampen in der Hue App.","Restauration non confirmée. Vérifiez les lampes dans l’application Hue.","No se pudo verificar la restauración. Comprueba las luces en Hue.","Nie potwierdzono przywrócenia. Sprawdź lampy w Hue."});
  TEXT.put("saved_off",new String[]{"Vybraný můstek je uložený. Nativní synchronizaci můžete zapnout v hlavní nabídce.","Bridge selection saved. You can start native sync from the main menu.","Die ausgewählte Bridge wurde gespeichert. Sie können die native Synchronisierung im Hauptmenü starten.","Le pont sélectionné est enregistré. Vous pouvez lancer la synchronisation native depuis le menu principal.","El puente seleccionado se ha guardado. Puedes iniciar la sincronización nativa desde el menú principal.","Wybrany mostek został zapisany. Synchronizację natywną można uruchomić z menu głównego."});
  TEXT.put("pro_unconfirmed",new String[]{"Nativní režim pro tento Hue Bridge Pro není potvrzený. Použijte Přímou synchronizaci.", "Native support for this Hue Bridge Pro is unconfirmed. Use Direct Sync.", "Die native Unterstützung für diese Hue Bridge Pro ist nicht bestätigt. Verwenden Sie die direkte Synchronisierung.", "La prise en charge native de ce Hue Bridge Pro n’est pas confirmée. Utilisez la synchronisation directe.", "No se ha confirmado la compatibilidad nativa con este Hue Bridge Pro. Usa la sincronización directa.", "Nie potwierdzono obsługi tego Hue Bridge Pro w trybie natywnym. Użyj synchronizacji bezpośredniej."});
  TEXT.put("check_model",new String[]{"V nastavení můstku znovu načtěte světla pro ověření modelu.", "Reload the lights in Bridge setup to verify the model.", "Laden Sie die Lampen in der Bridge-Konfiguration erneut, um das Modell zu prüfen.", "Rechargez les lampes dans la configuration du pont pour vérifier le modèle.", "Vuelve a cargar las luces en la configuración del puente para verificar el modelo.", "Załaduj ponownie lampy w konfiguracji mostka, aby sprawdzić model."});
  TEXT.put("native_saved",new String[]{"Konfigurace uložena. Přepínač nativní synchronizace je zapnutý.", "Configuration saved. The native sync switch is on.", "Konfiguration gespeichert. Der Schalter für die native Synchronisierung ist eingeschaltet.", "Configuration enregistrée. La synchronisation native est activée.", "Configuración guardada. La sincronización nativa está activada.", "Konfiguracja zapisana. Przełącznik synchronizacji natywnej jest włączony."});
  TEXT.put("subset_count",new String[]{"Uloženo. Vybraná světla: %1$d z %2$d.", "Saved. Selected lights: %1$d of %2$d.", "Gespeichert. Ausgewählte Lampen: %1$d von %2$d.", "Enregistré. Lampes sélectionnées : %1$d sur %2$d.", "Guardado. Luces seleccionadas: %1$d de %2$d.", "Zapisano. Wybrane lampy: %1$d z %2$d."});
  TEXT.put("gain",new String[]{"Celkový jas vybraných světel", "Overall brightness of selected lights", "Gesamthelligkeit der ausgewählten Lampen", "Luminosité globale des lampes sélectionnées", "Brillo general de las luces seleccionadas", "Łączna jasność wybranych lamp"});
  TEXT.put("discard",new String[]{"Zahodit změny", "Discard changes", "Änderungen verwerfen", "Ignorer les modifications", "Descartar cambios", "Odrzuć zmiany"});
  TEXT.put("dirty",new String[]{"Uložit změny nastavení světel?", "Save changes to light settings?", "Änderungen an den Lampeneinstellungen speichern?", "Enregistrer les modifications apportées aux lampes ?", "¿Guardar los cambios de las luces?", "Zapisać zmiany ustawień świateł?"});
  TEXT.put("no_side",new String[]{"Vybraná strana TV nemá zóny Ambilight. Změňte polohu označeného světla.", "The selected TV side has no Ambilight zones. Change the marked light position.", "An dieser TV-Seite gibt es keine Ambilight-Zonen. Ändern Sie die markierte Lampenposition.", "Ce côté du téléviseur ne possède pas de zones Ambilight. Modifiez la position indiquée.", "Este lado del televisor no tiene zonas Ambilight. Cambia la posición marcada.", "Po tej stronie telewizora nie ma stref Ambilight. Zmień oznaczoną pozycję lampy."});
  TEXT.put("pro_direct",new String[]{"Nativní služba Philips na této TV nepodporuje Hue Bridge Pro. Pro tento můstek použijte Přímou synchronizaci v hlavní nabídce.", "The native Philips service on this TV does not support Hue Bridge Pro. Use Direct Sync in the main menu for this bridge.", "Der native Philips-Dienst auf diesem Fernseher unterstützt die Hue Bridge Pro nicht. Verwenden Sie für diese Bridge die direkte Synchronisierung im Hauptmenü.", "Le service Philips natif de ce téléviseur ne prend pas en charge le Hue Bridge Pro. Pour ce pont, utilisez la synchronisation directe du menu principal.", "El servicio nativo de Philips de este televisor no admite Hue Bridge Pro. Para este puente, usa la sincronización directa del menú principal.", "Usługa Philips w tym telewizorze nie obsługuje Hue Bridge Pro. Dla tego mostka wybierz synchronizację bezpośrednią w menu głównym."});
  TEXT.put("reopen",new String[]{"Po instalaci aplikaci znovu otevřete. Pokud běží přímá synchronizace, při instalaci se pozastaví a po otevření se ji aplikace pokusí obnovit.", "Reopen the app after installation. If Direct Sync is running, it will pause for the update and the app will try to resume it when reopened.", "Öffnen Sie die App nach der Installation erneut. Eine laufende direkte Synchronisierung wird für das Update pausiert. Beim Öffnen versucht die App, sie fortzusetzen.", "Rouvrez l’application après l’installation. Si la synchronisation directe est active, elle sera suspendue pendant la mise à jour. L’application tentera de la reprendre à la réouverture.", "Vuelva a abrir la aplicación tras la instalación. Si la sincronización directa está activa, se pausará durante la actualización y la aplicación intentará reanudarla al abrirse.", "Po instalacji otwórz aplikację ponownie. Aktywna synchronizacja bezpośrednia zostanie wstrzymana na czas aktualizacji. Po otwarciu aplikacja spróbuje ją wznowić."});
  TEXT.put("stable_old",new String[]{"Stabilní verze %s má nižší číslo sestavení. Po vypnutí beta verzí můžete počkat na novější stabilní vydání.\n\nPro dřívější návrat je nutné betu odinstalovat a stabilní APK nainstalovat ručně. Odinstalace smaže místní nastavení i párování aplikace. Předem si zálohu zkopírujte mimo aplikaci a ověřte, zda ji starší verze umí obnovit.", "Stable version %s has a lower build number. With beta updates off, you can wait for a newer stable release.\n\nTo switch sooner, uninstall the beta and install the stable APK manually. Uninstalling deletes local settings and pairing data. First save a backup outside the app and check whether the older version can restore it.", "Die stabile Version %s hat eine niedrigere Build-Nummer. Wenn Sie Betaversionen deaktivieren, können Sie auf eine neuere stabile Version warten.\n\nFür einen früheren Wechsel müssen Sie die Betaversion deinstallieren und die stabile APK manuell installieren. Dabei werden lokale Einstellungen und Kopplungsdaten gelöscht. Speichern Sie vorher eine Sicherung außerhalb der App und prüfen Sie, ob die ältere Version sie wiederherstellen kann.", "La version stable %s a un numéro de build inférieur. Vous pouvez désactiver les versions bêta et attendre une version stable plus récente.\n\nPour revenir maintenant à une version antérieure, désinstallez la bêta et installez manuellement l’APK stable. La désinstallation efface les réglages locaux et les données d’association. Enregistrez d’abord une sauvegarde hors de l’application et vérifiez que l’ancienne version peut la restaurer.", "La versión estable %s tiene un número de compilación inferior. Puedes desactivar las betas y esperar una versión estable más reciente.\n\nPara volver antes, desinstala la beta e instala manualmente el APK estable. La desinstalación borra los ajustes locales y los datos de vinculación. Guarda primero una copia de seguridad fuera de la aplicación y comprueba si la versión anterior puede restaurarla.", "Wersja stabilna %s ma niższy numer kompilacji. Możesz wyłączyć aktualizacje beta i poczekać na nowszą wersję stabilną.\n\nAby wrócić wcześniej, odinstaluj wersję beta i ręcznie zainstaluj stabilny plik APK. Odinstalowanie usuwa ustawienia lokalne i dane parowania. Najpierw zapisz kopię zapasową poza aplikacją i sprawdź, czy starsza wersja może ją przywrócić."});
  TEXT.put("area_help",new String[]{"Načíst oblasti označí všechna světla ve zvolené oblasti. Změny potvrďte uložením. Při částečném výběru aplikace při startu použije odpovídající oblast nebo vytvoří Ambilight+Hue TV-App (případně s číslem). Chování po zastavení nastavte u této oblasti v aplikaci Philips Hue.", "Load areas selects all lights in the chosen area for editing. Choose Save to keep the selection. At sync start, a subset uses a matching area or creates Ambilight+Hue TV-App (with a number if needed). Set the after-sync behaviour for that area in the Philips Hue app.", "\"Hue-Entertainment-Bereiche laden\" wählt alle Lampen im gewählten Bereich zur Bearbeitung aus. Auswahl mit \"Speichern\" übernehmen. Bei einer Teilauswahl verwendet die App beim Start einen passenden Hue-Entertainment-Bereich oder erstellt einen neuen mit dem Namen \"Ambilight+Hue TV-App\" (ggf. mit Nummer). Das Verhalten der Lampen nach dem Stopp der Synchronisierung für diesen Hue-Entertainment-Bereich wird in der Philips Hue-App eingestellt.", "Charger les zones sélectionne toutes les lampes de la zone choisie. Enregistrez pour conserver la sélection. Au démarrage, une sélection partielle utilise une zone correspondante ou crée Ambilight+Hue TV-App (avec un numéro si nécessaire). Réglez le comportement à l’arrêt pour cette zone dans l’application Philips Hue.", "Cargar zonas selecciona todas las luces de la zona elegida. Pulsa Guardar para aplicar la selección. Al iniciar con algunas luces, se usa una zona coincidente o se crea Ambilight+Hue TV-App (numerada si hace falta). Configura el comportamiento al detenerse para esa zona en Philips Hue.", "Wczytanie stref zaznacza wszystkie lampy w wybranej strefie. Zapisz, aby zachować wybór. Przy częściowym wyborze aplikacja użyje pasującej strefy lub utworzy Ambilight+Hue TV-App (w razie potrzeby z numerem). Zachowanie po zatrzymaniu ustaw dla tej strefy w Philips Hue."});
  TEXT.put("brightness_invalid",new String[]{"Nelze uložit jas světla. Zkontrolujte jas v aplikaci Hue a zkuste to znovu.", "Cannot save the light brightness. Check it in the Hue app and try again.", "Die Helligkeit lässt sich nicht speichern. Prüfen Sie sie in der Philips Hue-App und versuchen Sie es erneut.", "Impossible d’enregistrer la luminosité. Vérifiez-la dans l’application Hue et réessayez.", "No se puede guardar el brillo. Compruébalo en la aplicación Hue e inténtalo de nuevo.", "Nie można zapisać jasności. Sprawdź ją w aplikacji Hue i spróbuj ponownie."});
  TEXT.put("brightness_mismatch",new String[]{"Můstek opakovaně nehlásí shodný jas světla. Počkejte, až se jas ustálí, a spusťte synchronizaci znovu.", "The Bridge could not confirm a consistent brightness for one light. Wait for the lights to settle and start sync again.", "Die Hue-Bridge meldet für eine Lampe keine einheitliche Helligkeit. Warten Sie, bis die Helligkeit stabil ist, und starten Sie die Synchronisierung erneut.", "Le pont ne confirme pas une luminosité cohérente pour une lampe. Attendez que la luminosité se stabilise et relancez la synchronisation.", "El puente no confirma un brillo coherente para una luz. Espera a que se estabilice el brillo y vuelve a iniciar la sincronización.", "Mostek nie potwierdził zgodnej jasności jednej z lamp. Poczekaj, aż jasność się ustabilizuje, i ponownie uruchom synchronizację."});
  TEXT.put("bridge_check_failed",new String[]{"Vybraný můstek se nepodařilo ověřit. Zkontrolujte připojení a párování můstku a načtěte oblasti znovu.", "Could not verify the selected Bridge. Check its connection and pairing, then reload the areas.", "Die ausgewählte Hue-Bridge konnte nicht überprüft werden. Prüfen Sie Verbindung und Kopplung und laden Sie die Hue-Entertainment-Bereiche erneut.", "Impossible de vérifier le pont sélectionné. Vérifiez sa connexion et son association, puis rechargez les zones.", "No se pudo verificar el puente seleccionado. Comprueba la conexión y la vinculación y vuelve a cargar las zonas.", "Nie udało się zweryfikować wybranego mostka. Sprawdź połączenie i parowanie, a następnie ponownie wczytaj strefy."});
  TEXT.put("area_read_failed",new String[]{"Můstek byl ověřen, ale zábavní oblasti se nepodařilo načíst. Zkontrolujte je v aplikaci Philips Hue a opakujte načtení.", "Bridge verified. Could not load Entertainment areas. Check them in the Philips Hue app and reload.", "Hue-Bridge überprüft. Die Hue-Entertainment-Bereiche konnten nicht geladen werden. Prüfen Sie sie in der Philips Hue App und laden Sie sie erneut.", "Pont vérifié. Impossible de charger les zones de divertissement. Vérifiez-les dans l’application Philips Hue et rechargez-les.", "Puente verificado. No se pudieron cargar las zonas de ocio. Compruébalas en la aplicación Philips Hue y vuelve a cargarlas.", "Mostek zweryfikowany. Nie udało się wczytać stref rozrywki. Sprawdź je w aplikacji Philips Hue i wczytaj ponownie."});
  TEXT.put("pin_failed",new String[]{"Párování se nezdařilo. Vyžádejte nový PIN. Podrobnosti jsou v diagnostice.","Pairing failed. Request a new PIN. See diagnostics for details.","Kopplung fehlgeschlagen. Fordern Sie eine neue PIN an. Details stehen in der Diagnose.","Échec de l’association. Demandez un nouveau code PIN. Consultez le diagnostic.","Error al vincular. Solicite otro PIN y consulte el diagnóstico.","Parowanie nie powiodło się. Poproś o nowy PIN i sprawdź diagnostykę."});
  TEXT.put("zones_test",new String[]{"Ověřit barvy z TV","Test TV colours","TV-Farben prüfen","Tester les couleurs du téléviseur","Probar colores del televisor","Sprawdź kolory telewizora"});
  TEXT.put("zones_wait",new String[]{"Ověřuji zóny Ambilight…","Checking Ambilight zones…","Ambilight-Zonen werden geprüft …","Vérification des zones Ambilight…","Comprobando zonas Ambilight…","Sprawdzanie stref Ambilight…"});
  TEXT.put("zones_pending",new String[]{"Spárujte TV a ověřte barvy","Pair the TV and test colours","TV koppeln und Farben prüfen","Associez le téléviseur et testez les couleurs","Vincule el televisor y pruebe los colores","Sparuj telewizor i sprawdź kolory"});
  TEXT.put("zones_ready",new String[]{"Data zón jsou dostupná","Zone data available","Zonendaten verfügbar","Données des zones disponibles","Datos de zonas disponibles","Dane stref są dostępne"});
  TEXT.put("zones_failed",new String[]{"Zóny nelze přečíst. Zapněte Ambilight, ověřte párování TV a test opakujte.","Cannot read zones. Turn on Ambilight, check TV pairing and retry.","Zonen nicht lesbar. Aktivieren Sie Ambilight, prüfen Sie die TV-Kopplung und wiederholen Sie den Test.","Impossible de lire les zones. Activez Ambilight, vérifiez l’association avec le téléviseur et réessayez.","No se pueden leer las zonas. Active Ambilight, compruebe la vinculación del televisor y repita la prueba.","Nie można odczytać stref. Włącz Ambilight, sprawdź parowanie telewizora i ponów test."});
  TEXT.put("pixels_auto",new String[]{"JointSpace – automaticky","JointSpace – automatic","JointSpace – automatisch","JointSpace – automatique","JointSpace – automático","JointSpace – automatycznie"});
  TEXT.put("legacy_native",new String[]{"Nativní režim v průvodci Philips","Native mode in the Philips wizard","Nativer Modus im Philips-Assistenten","Mode natif dans l’assistant Philips","Modo nativo en el asistente de Philips","Tryb natywny w kreatorze Philips"});
  TEXT.put("backup_local",new String[]{"Záloha, obnova a smazání se týkají pouze této aplikace. Nastavení Philips zůstane zachováno.","Backup, restore and wipe apply only to this app. Philips settings stay unchanged.","Sichern, Wiederherstellen und Löschen betreffen nur diese App. Die Philips-Einstellungen bleiben erhalten.","La sauvegarde, la restauration et l’effacement concernent uniquement cette application. Les réglages Philips restent inchangés.","La copia, la restauración y el borrado solo afectan a esta aplicación. Los ajustes de Philips se conservan.","Kopia, przywracanie i kasowanie dotyczą tylko tej aplikacji. Ustawienia Philips pozostają bez zmian."});
  TEXT.put("diag_permission",new String[]{"Povolit zápis diagnostiky do Download/Ambilight+HUE/Diag? Bez oprávnění zůstane v úložišti aplikace.","Allow diagnostic logs in Download/Ambilight+HUE/Diag? Without storage permission, logs stay in app storage.","Diagnoseprotokolle im Ordner \"Download/Ambilight+HUE/Diag\" speichern? Ohne Speicherberechtigung bleiben sie im App-Speicher.","Enregistrer les journaux dans Download/Ambilight+HUE/Diag ? Sans autorisation, ils restent dans le stockage de l’application.","¿Guardar registros en Download/Ambilight+HUE/Diag? Sin permiso se guardan en el almacenamiento de la aplicación.","Zapisywać diagnostykę w Download/Ambilight+HUE/Diag? Bez uprawnienia dzienniki pozostaną w pamięci aplikacji."});
  TEXT.put("tv_qr_pair",new String[]{"Spárovat aplikaci s TV","Pair the app with the TV","App mit dem Fernseher koppeln","Associer l’application au téléviseur","Vincular la app con el televisor","Sparuj aplikację z telewizorem"});
  TEXT.put("tv_qr_wait",new String[]{"Párování aplikace s TV…","Pairing the app with the TV…","App wird mit dem Fernseher gekoppelt …","Association de l’application au téléviseur…","Vinculando la app con el televisor…","Parowanie aplikacji z telewizorem…"});
  TEXT.put("tv_qr_consent",new String[]{"V dialogu Androidu povolte sdílení celé obrazovky. Aplikace přečte párovací QR kód Philips a snímání ukončí. Obraz se neukládá ani nikam neposílá.","Allow full-screen sharing in the Android dialog. The app reads the Philips pairing QR code and stops capture. Screen images are neither saved nor sent.","Im Android-Dialog den gesamten Bildschirm freigeben. Die App liest den Philips-Kopplungs-QR-Code und beendet die Aufnahme. Bildschirmbilder werden weder gespeichert noch gesendet.","Autorisez le partage de tout l’écran dans Android. L’application lit le QR code d’association Philips puis arrête la capture. Les images ne sont ni enregistrées ni envoyées.","Permite compartir toda la pantalla en Android. La app lee el código QR de vinculación de Philips y detiene la captura. Las imágenes no se guardan ni se envían.","Zezwól w Androidzie na udostępnienie całego ekranu. Aplikacja odczyta kod QR parowania Philips i zakończy przechwytywanie. Obrazy nie są zapisywane ani wysyłane."});
  TEXT.put("tv_qr_success",new String[]{"Aplikace byla spárována s TV.","The app is paired with the TV.","Die App ist mit dem Fernseher gekoppelt.","L’application est associée au téléviseur.","La app está vinculada con el televisor.","Aplikacja została sparowana z telewizorem."});
  TEXT.put("tv_qr_cancelled",new String[]{"Párování bylo zrušeno.","Pairing was cancelled.","Die Kopplung wurde abgebrochen.","L’association a été annulée.","Se canceló la vinculación.","Parowanie zostało anulowane."});
  TEXT.put("tv_qr_failed",new String[]{"Párování přes QR kód se nezdařilo. Podrobnosti jsou v diagnostice.","QR pairing failed. See diagnostics for details.","QR-Kopplung fehlgeschlagen. Details stehen in der Diagnose.","L’association par QR code a échoué. Consultez le diagnostic.","No se pudo vincular mediante QR. Consulta el diagnóstico.","Parowanie kodem QR nie powiodło się. Sprawdź diagnostykę."});
  TEXT.put("tv_qr_unavailable",new String[]{"Párování přes QR kód není na této TV dostupné.","QR pairing is unavailable on this TV.","Die QR-Kopplung ist auf diesem Fernseher nicht verfügbar.","L’association par QR code est indisponible sur ce téléviseur.","La vinculación mediante QR no está disponible en este televisor.","Parowanie kodem QR jest niedostępne na tym telewizorze."});
  TEXT.put("tv_qr_again",new String[]{"Spárovat aplikaci s TV znovu?","Pair the app with the TV again?","App erneut mit dem Fernseher koppeln?","Associer de nouveau l’application au téléviseur ?","¿Volver a vincular la app con el televisor?","Sparować aplikację z telewizorem ponownie?"});
  TEXT.put("pair_next",new String[]{"Spárujte aplikaci s TV a potom načtěte a nastavte světla.","Pair the app with the TV, then load and configure the lights.","App mit dem Fernseher koppeln, danach Lampen laden und konfigurieren.","Associez l’application au téléviseur, puis chargez et configurez les lampes.","Vincula la app con el televisor y después carga y configura las luces.","Sparuj aplikację z telewizorem, a następnie wczytaj i skonfiguruj światła."});
  TEXT.put("help",new String[]{"Vyhledejte a spárujte Hue Bridge. Potom spárujte aplikaci s TV a nastavte světla.","Find and pair the Hue Bridge. Then pair the app with the TV and configure the lights.","Hue-Bridge suchen und koppeln. Danach die App mit dem Fernseher koppeln und die Lampen konfigurieren.","Recherchez et associez le pont Hue. Associez ensuite l’application au téléviseur et configurez les lampes.","Busca y vincula Hue Bridge. Después vincula la app con el televisor y configura las luces.","Wyszukaj i sparuj mostek Hue. Następnie sparuj aplikację z telewizorem i skonfiguruj światła."});
  TEXT.put("backup_menu",new String[]{"Záloha / Obnova / Smazání","Backup / Restore / Wipe","App-Einstellungen: Sichern / Wiederherstellen / Löschen","Sauvegarde / Restauration / Effacement","Copia / Restaurar / Borrar","Kopia / Przywracanie / Usuwanie"});
  TEXT.put("backup_hint",new String[]{"Zálohy se ukládají do Download/Ambilight+HUE/Backup/. Před obnovou zastavte synchronizaci.","Backups are saved in Download/Ambilight+HUE/Backup/. Stop synchronization before restoring.","Sicherungen liegen im Ordner \"Download/Ambilight+HUE/Backup/\". Vor dem Wiederherstellen die Synchronisierung stoppen.","Les sauvegardes sont enregistrées dans Download/Ambilight+HUE/Backup/. Arrêtez la synchronisation avant de restaurer.","Las copias se guardan en Download/Ambilight+HUE/Backup/. Detén la sincronización antes de restaurar.","Kopie są zapisywane w Download/Ambilight+HUE/Backup/. Przed przywróceniem zatrzymaj synchronizację."});
  TEXT.put("backup_export",new String[]{"Záloha","Backup","Sichern","Sauvegarder","Crear copia","Utwórz kopię"});
  TEXT.put("backup_import",new String[]{"Obnova","Restore","Wiederherstellen","Restaurer","Restaurar","Przywróć"});
  TEXT.put("backup_wipe",new String[]{"Smazání","Wipe","Löschen","Effacer","Borrar","Usuń"});
  TEXT.put("backup_air_option",new String[]{
   "Po smazání otevřít nastavení Ambilight Air",
   "Open Ambilight Air settings after wiping",
   "Nach dem Löschen die Ambilight-Air-Einstellungen öffnen",
   "Ouvrir les réglages Ambilight Air après l’effacement",
   "Abrir los ajustes de Ambilight Air después de borrar",
   "Po usunięciu otwórz ustawienia Ambilight Air"
  });
  TEXT.put("backup_air_hint",new String[]{
   "Pokud zaškrtnete volbu Ambilight Air, po smazání nastavení aplikace v otevřeném panelu Air zvolte „Resetovat konfiguraci“ a potvrďte.",
   "If you select the Ambilight Air option, choose “Reset configuration” in the Air settings that open after the app settings are erased, then confirm.",
   "Wenn Sie die Ambilight-Air-Option auswählen, wählen Sie nach dem Löschen der App-Einstellungen im geöffneten Menü „Konfiguration zurücksetzen“ und bestätigen Sie.",
   "Si vous cochez l’option Ambilight Air, choisissez « Réinitialiser la configuration » dans les réglages qui s’ouvrent après l’effacement des réglages de l’application, puis confirmez.",
   "Si marcas la opción Ambilight Air, selecciona «Restablecer configuración» en los ajustes que se abren al borrar los de la aplicación y confirma.",
   "Jeśli zaznaczysz opcję Ambilight Air, po usunięciu ustawień aplikacji wybierz „Resetuj konfigurację” w otwartym menu Air i potwierdź."
  });
  TEXT.put("backup_air_unavailable",new String[]{
   "Nastavení aplikace bylo smazáno. Nastavení Ambilight Air se nepodařilo otevřít.",
   "App settings were erased. Ambilight Air settings could not be opened.",
   "Die App-Einstellungen wurden gelöscht. Die Ambilight-Air-Einstellungen konnten nicht geöffnet werden.",
   "Les réglages de l’application ont été effacés. Impossible d’ouvrir les réglages Ambilight Air.",
   "Se borraron los ajustes de la aplicación. No se pudieron abrir los ajustes de Ambilight Air.",
   "Ustawienia aplikacji zostały usunięte. Nie udało się otworzyć ustawień Ambilight Air."
  });
  TEXT.put("backup_browse",new String[]{"Vybrat jiný soubor…","Browse for another file…","Andere Datei auswählen …","Choisir un autre fichier…","Elegir otro archivo…","Wybierz inny plik…"});
  TEXT.put("backup_confirm_import",new String[]{"Nahradit současné nastavení vybranou zálohou?","Replace the current settings with the selected backup?","Aktuelle Einstellungen durch die ausgewählte Sicherung ersetzen?","Remplacer les réglages actuels par la sauvegarde sélectionnée ?","¿Sustituir los ajustes actuales por la copia seleccionada?","Zastąpić bieżące ustawienia wybraną kopią?"});
  TEXT.put("backup_confirm_wipe",new String[]{"Smazat nastavení a párování aplikace? Soubory záloh zůstanou uložené.","Erase the app settings and pairing data? Backup files will be kept.","App-Einstellungen und Kopplungsdaten löschen? Sicherungsdateien bleiben erhalten.","Effacer les réglages et les associations de l’application ? Les sauvegardes seront conservées.","¿Borrar los ajustes y la vinculación de la aplicación? Se conservarán las copias.","Usunąć ustawienia i dane parowania aplikacji? Pliki kopii zostaną zachowane."});
  TEXT.put("backup_created",new String[]{"Šifrovaná záloha uložena.","Encrypted backup saved.","Verschlüsselte Sicherung gespeichert.","Sauvegarde chiffrée enregistrée.","Copia cifrada guardada.","Zapisano zaszyfrowaną kopię."});
  TEXT.put("backup_restored",new String[]{"Nastavení obnoveno.","Settings restored.","Einstellungen wiederhergestellt.","Réglages restaurés.","Ajustes restaurados.","Przywrócono ustawienia."});
  TEXT.put("backup_wiped",new String[]{"Nastavení aplikace smazáno.","App settings erased.","App-Einstellungen gelöscht.","Réglages de l’application effacés.","Ajustes de la aplicación borrados.","Usunięto ustawienia aplikacji."});
  TEXT.put("backup_invalid",new String[]{"Soubor zálohy nelze ověřit. Nastavení nebylo změněno.","The backup could not be verified. Settings were not changed.","Die Sicherung konnte nicht geprüft werden. Die Einstellungen wurden nicht geändert.","Impossible de vérifier la sauvegarde. Les réglages sont inchangés.","No se pudo verificar la copia. Los ajustes no se modificaron.","Nie udało się zweryfikować kopii. Ustawienia nie zostały zmienione."});
  TEXT.put("backup_error",new String[]{"Operace se nezdařila. Podrobnosti jsou v diagnostice.","Operation failed. See diagnostics for details.","Vorgang fehlgeschlagen. Details stehen in der Diagnose.","L’opération a échoué. Consultez le diagnostic.","La operación falló. Consulta el diagnóstico.","Operacja nie powiodła się. Sprawdź diagnostykę."});
  TEXT.put("backup_rollback",new String[]{"Obnova byla přerušena. Nejprve vraťte předchozí nastavení.","Restore was interrupted. Recover the previous settings first.","Die Wiederherstellung wurde unterbrochen. Zuerst die vorherigen Einstellungen wiederherstellen.","La restauration a été interrompue. Récupérez d’abord les réglages précédents.","Se interrumpió la restauración. Recupera primero los ajustes anteriores.","Przerwano przywracanie. Najpierw przywróć poprzednie ustawienia."});
  TEXT.put("backup_recover",new String[]{"Vrátit předchozí nastavení","Recover previous settings","Vorherige Einstellungen wiederherstellen","Récupérer les réglages précédents","Recuperar los ajustes anteriores","Przywróć poprzednie ustawienia"});
  TEXT.put("backup_picker_missing",new String[]{"Výběr souboru není na této TV dostupný.","The file picker is unavailable on this TV.","Die Dateiauswahl ist auf diesem TV nicht verfügbar.","Le sélecteur de fichiers est indisponible sur ce téléviseur.","El selector de archivos no está disponible en este televisor.","Na tym telewizorze nie ma systemowego wyboru pliku."});
  TEXT.put("discovery_wait",new String[]{"Hledám můstky Hue. Zbývá %d s.","Searching for Hue Bridges. %d s left.","Suche nach Hue-Bridges. Noch %d s.","Recherche de ponts Hue. Encore %d s.","Buscando puentes Hue. Quedan %d s.","Wyszukiwanie mostków Hue. Pozostało %d s."});
  TEXT.put("bridge_count",new String[]{"Nalezené můstky Hue","Hue Bridges found","Gefundene Hue-Bridges","Ponts Hue détectés","Puentes Hue encontrados","Znalezione mostki Hue"});
  TEXT.put("pair_wait",new String[]{"Nyní stiskněte fyzické tlačítko na Hue Bridge. Zbývá %d s (nejvýše 120 s).","Now press the physical Hue Bridge button. %d s remaining (up to 120 s).","Jetzt die physische Hue-Bridge-Taste drücken. Noch %d s (maximal 120 s).","Appuyez maintenant sur le bouton physique du pont Hue. Encore %d s (120 s maximum).","Pulse ahora el botón físico de Hue Bridge. Quedan %d s (máximo 120 s).","Naciśnij teraz fizyczny przycisk mostka Hue. Pozostało %d s (maksymalnie 120 s)."});
  TEXT.put("pair",new String[]{"Spárovat Hue Bridge","Pair Hue Bridge","Hue-Bridge koppeln","Associer le pont Hue","Vincular Hue Bridge","Sparuj mostek Hue"});
  TEXT.put("pair_success",new String[]{"Můstek byl úspěšně spárován","Bridge paired successfully","Hue-Bridge erfolgreich gekoppelt","Pont associé avec succès","Puente vinculado correctamente","Mostek został pomyślnie sparowany"});
  TEXT.put("setup",new String[]{"Nastavit Bridge a žárovky","Set up Bridge and bulbs","Hue-Bridge und Lampen konfigurieren","Configurer le pont et les lampes","Configurar puente y bombillas","Skonfiguruj mostek i żarówki"});
  TEXT.put("native_wizard",new String[]{"Původní průvodce Philips","Original Philips wizard","Originaler Philips-Assistent","Assistant Philips d’origine","Asistente original de Philips","Oryginalny kreator Philips"});
  TEXT.put("select",new String[]{"Vyberte až 10 světel a nastavte jejich polohu a jas. Uložení předá nastavení Philips službě a zapne synchronizaci. Ambilight TV musí být zapnutý.","Select up to 10 lights and set their position and brightness. Saving sends the configuration to the Philips service and starts synchronization. The TV’s Ambilight must be on.","Bis zu 10 Hue-Lampen wählen und Position sowie Helligkeit einstellen. \"Speichern – Koppeln – Synchronisieren\" übergibt die Einrichtung an den Philips-Dienst und startet die Synchronisierung. TV-Ambilight muss eingeschaltet sein.","Sélectionnez jusqu’à 10 lampes et réglez leur position et leur luminosité. L’enregistrement transmet la configuration au service Philips et lance la synchronisation. Activez l’Ambilight du téléviseur.","Seleccione hasta 10 luces y ajuste su posición y brillo. Guardar transfiere la configuración al servicio Philips e inicia la sincronización. El Ambilight del TV debe estar encendido.","Wybierz do 10 świateł i ustaw ich położenie oraz jasność. Zapis przekaże konfigurację usłudze Philips i uruchomi synchronizację. Ambilight TV musi być włączony."});
  TEXT.put("position",new String[]{"Poloha","Position","Position","Position","Posición","Położenie"});
  TEXT.put("position_hint",new String[]{
   "Pohled zepředu. Šipkami zvolte polohu. OK potvrdí výběr, Zpět ho zruší.",
   "Front view. Choose a position with the arrows. OK confirms, Back cancels.",
   "Ansicht von vorn. Mit den Pfeiltasten wählen. OK bestätigt, ZURÜCK bricht ab.",
   "Vue de face. Choisissez avec les flèches. OK confirme, Retour annule.",
   "Vista frontal. Elige la posición con las flechas. OK confirma, Atrás cancela.",
   "Widok z przodu. Wybierz pozycję strzałkami. OK zatwierdza, Wstecz anuluje."});
  TEXT.put("brightness",new String[]{"Jas (1–10)","Brightness (1–10)","Helligkeit (1–10)","Luminosité (1–10)","Brillo (1–10)","Jasność (1–10)"});
  TEXT.put("save",new String[]{"Uložit – spárovat – synchronizovat","Save – pair – synchronize","Speichern – Koppeln – Synchronisieren","Enregistrer – associer – synchroniser","Guardar – vincular – sincronizar","Zapisz – sparuj – synchronizuj"});
  TEXT.put("saved",new String[]{"Konfigurace je uložená. Nativní služba byla spuštěna a přepínač synchronizace je zapnutý. Ověřte reakci světel.","Configuration saved. The native service was started and the synchronization switch is on. Check the lights’ response.","Konfiguration gespeichert. Der native Hue-Dienst wurde gestartet und die Synchronisierung ist eingeschaltet. Prüfen Sie die Hue-Lampen.","Configuration enregistrée. Le service natif a démarré et la synchronisation est activée. Vérifiez que les lampes réagissent.","Configuración guardada. El servicio nativo se inició y la sincronización está activada. Compruebe las luces.","Konfiguracja została zapisana. Usługa natywna została uruchomiona, a przełącznik synchronizacji jest włączony. Sprawdź reakcję świateł."});
  TEXT.put("pair_needed",new String[]{"Stiskněte tlačítko můstku a zvolte Spárovat, aby aplikace získala oba potřebné klíče.","Press the Bridge button and choose Pair so the app obtains both required keys.","Hue-Bridge-Taste drücken und Koppeln wählen, damit die App beide Schlüssel erhält.","Appuyez sur le bouton du pont et choisissez Associer pour obtenir les deux clés.","Pulse el botón del puente y elija Vincular para obtener ambas claves.","Naciśnij przycisk mostka i wybierz Paruj, aby aplikacja uzyskała oba wymagane klucze."});
  TEXT.put("trial_run",new String[]{"Spustit dočasný test můstku","Run temporary Bridge test","Vorübergehenden Hue-Bridge-Test starten","Lancer le test temporaire du pont","Iniciar prueba temporal del puente","Uruchom tymczasowy test mostka"});
  TEXT.put("trial_confirm",new String[]{"Test zkusí spustit nativní synchronizaci s můstkem %s. Před pokračováním odpojte původní můstek od sítě. Aplikace uloží zálohu a po testu nabídne její obnovení.","This test attempts to start native sync with Bridge %s. Disconnect the original Bridge from the network before continuing. The app saves a backup and offers to restore it after the test.","Dieser Test versucht, die native Synchronisierung mit der Hue-Bridge %s zu starten. Trennen Sie zuvor die bisherige Hue-Bridge vom Netzwerk. Die App erstellt eine Sicherung und bietet nach dem Test deren Wiederherstellung an.","Ce test tente de lancer la synchronisation native avec le pont %s. Déconnectez d’abord le pont d’origine du réseau. L’application crée une sauvegarde et propose de la restaurer après le test.","Esta prueba intenta iniciar la sincronización nativa con el puente %s. Desconecta de la red el puente original antes de continuar. La app guarda una copia y ofrece restaurarla al terminar.","Test spróbuje uruchomić synchronizację natywną z mostkiem %s. Najpierw odłącz poprzedni mostek od sieci. Aplikacja zapisze kopię i umożliwi jej przywrócenie po teście."});
  TEXT.put("trial_pending",new String[]{"Test můstku probíhá nebo byl přerušen. Záloha původní konfigurace je uložená. Až skončíte, znovu připojte původní můstek a obnovte konfiguraci.","The Bridge test is running or was interrupted. The original configuration is backed up. When finished, reconnect the original Bridge and restore the configuration.","Der Hue-Bridge-Test läuft oder wurde unterbrochen. Die ursprüngliche Konfiguration ist gesichert. Verbinden Sie danach die bisherige Hue-Bridge erneut und stellen Sie die Konfiguration wieder her.","Le test du pont est en cours ou a été interrompu. La configuration d’origine est sauvegardée. Une fois le test terminé, reconnectez le pont d’origine et restaurez la configuration.","La prueba del puente está en curso o se ha interrumpido. La configuración original está respaldada. Cuando termines, vuelve a conectar el puente original y restaura la configuración.","Test mostka trwa lub został przerwany. Kopia pierwotnej konfiguracji jest zapisana. Po teście podłącz ponownie poprzedni mostek i przywróć konfigurację."});
  TEXT.put("trial_restore",new String[]{"Obnovit konfiguraci původního můstku","Restore original Bridge configuration","Konfiguration der bisherigen Hue-Bridge wiederherstellen","Restaurer la configuration du pont d’origine","Restaurar la configuración del puente original","Przywróć konfigurację poprzedniego mostka"});
  TEXT.put("trial_restored",new String[]{"Původní konfigurace můstku byla obnovena a ověřena. Nativní synchronizace je vypnutá.","The original Bridge configuration was restored and verified. Native sync is off.","Die ursprüngliche Konfiguration der Hue-Bridge wurde wiederhergestellt und geprüft. Die native Synchronisierung ist ausgeschaltet.","La configuration du pont d’origine a été restaurée et vérifiée. La synchronisation native est désactivée.","Se ha restaurado y verificado la configuración del puente original. La sincronización nativa está desactivada.","Przywrócono i sprawdzono konfigurację poprzedniego mostka. Synchronizacja natywna jest wyłączona."});
  TEXT.put("trial_backup_unavailable",new String[]{"Test nelze spustit. Původní konfigurace neobsahuje všechny údaje potřebné k obnovení.","The test cannot start because the original configuration is missing data needed for restoration.","Der Test kann nicht starten, da in der ursprünglichen Konfiguration Angaben für die Wiederherstellung fehlen.","Le test ne peut pas démarrer. Il manque des données nécessaires à la restauration de la configuration d’origine.","La prueba no puede iniciarse porque faltan datos necesarios para restaurar la configuración original.","Test nie może się rozpocząć, ponieważ brakuje danych potrzebnych do przywrócenia pierwotnej konfiguracji."});
  TEXT.put("trial_pair_tv_first",new String[]{"Před testem můstku spárujte aplikaci s TV.","Pair the app with the TV before running the Bridge test.","Koppeln Sie die App vor dem Hue-Bridge-Test mit dem Fernseher.","Associez l’application au téléviseur avant de lancer le test du pont.","Vincula la app con el televisor antes de iniciar la prueba del puente.","Sparuj aplikację z telewizorem przed uruchomieniem testu mostka."});
  TEXT.put("recover",new String[]{"Obnovit předchozí konfiguraci","Restore previous configuration","Vorherige Konfiguration wiederherstellen","Restaurer la configuration précédente","Restaurar configuración anterior","Przywróć poprzednią konfigurację"});
  TEXT.put("recovery",new String[]{"Předchozí zápis nebyl dokončen. Nejdřív obnovte zálohu. Diagnostika: ","The previous save did not complete. Restore the backup first. Diagnostics: ","Der letzte Speichervorgang wurde nicht abgeschlossen. Zuerst Sicherung wiederherstellen. Diagnose: ","L’enregistrement précédent n’a pas abouti. Restaurez d’abord la sauvegarde. Diagnostic : ","No se completó el guardado anterior. Restaure primero la copia. Diagnóstico: ","Poprzedni zapis nie został ukończony. Najpierw przywróć kopię. Diagnostyka: "});
  TEXT.put("restored",new String[]{"Původní konfigurace byla obnovena.","Previous configuration restored.","Vorherige Konfiguration wiederhergestellt.","Configuration précédente restaurée.","Configuración anterior restaurada.","Przywrócono poprzednią konfigurację."});
  TEXT.put("failed_restored",new String[]{"Uložení selhalo; původní konfigurace byla obnovena. Diagnostika: ","Saving failed; the previous configuration was restored. Diagnostics: ","Speichern fehlgeschlagen; vorherige Konfiguration wiederhergestellt. Diagnose: ","Échec de l’enregistrement ; configuration précédente restaurée. Diagnostic : ","Error al guardar; se restauró la configuración anterior. Diagnóstico: ","Zapis nie powiódł się; przywrócono poprzednią konfigurację. Diagnostyka: "});
  TEXT.put("choose",new String[]{"Vyberte alespoň jednu žárovku.","Select at least one light.","Wählen Sie mindestens eine Hue-Lampe.","Sélectionnez au moins une lampe.","Seleccione al menos una luz.","Wybierz co najmniej jedną żarówkę."});
  TEXT.put("found",new String[]{"Můstek nalezen. Ověřte jeho IP a zvolte Spárovat nebo Načíst.","Bridge found. Check its IP and choose Pair or Load.","Hue-Bridge gefunden. IP-Adresse prüfen und Koppeln oder Laden wählen.","Pont trouvé. Vérifiez son adresse IP, puis choisissez Associer ou Charger.","Puente encontrado. Compruebe su IP y elija Vincular o Cargar.","Znaleziono mostek. Sprawdź jego IP i wybierz Paruj lub Wczytaj."});
  TEXT.put("air_bottom",new String[]{"B – Air 10","B – Air 10","B – Air 10","B – Air 10","B – Air 10","B – Air 10"});
  TEXT.put("air_bottom_hint",new String[]{
   "B sleduje barvu uprostřed spodního okraje obrazu (zóna 10 Ambilight Air).",
   "B follows the colour at the bottom centre of the picture using Ambilight Air zone 10.",
   "B folgt der Farbe der unteren Bildmitte mithilfe der Zone 10 von Ambilight Air.",
   "B suit la couleur au centre du bord inférieur de l’image (zone 10 d’Ambilight Air).",
   "B sigue el color del centro del borde inferior (zona 10 de Ambilight Air).",
   "B śledzi kolor pośrodku dolnej krawędzi obrazu (strefa 10 Ambilight Air)."});
  TEXT.put("virtual_bottom",new String[]{"B – virtuální","B – Virtual","B – virtuell","B – virtuelle","B – virtual","B – wirtualny"});
  TEXT.put("virtual_bottom_hint",new String[]{
   "Virtuální pozice B pod TV používá průměr barev L1 a R1.",
   "Virtual position B below the TV averages the colours of L1 and R1.",
   "Die virtuelle Position B mischt die Farben von L1 und R1 zu je 50 %.",
   "La position virtuelle B, sous le téléviseur, utilise la moyenne des couleurs de L1 et R1.",
   "La posición virtual B usa el promedio de los colores de L1 y R1.",
   "Wirtualna pozycja B łączy kolory L1 i R1 w równych proporcjach."});
 }
 static String[] positions(Context c,boolean virtualBottom){
  return positions(c,virtualBottom,false);
 }
 static String[] positions(Context c,boolean virtualBottom,boolean airBottom){
  String[] names=positions(c);
  if(airBottom)names[9]=get(c,"air_bottom");
  if(virtualBottom)names[9]=get(c,"virtual_bottom");
  return names;
 }
 static String powerShellGuide(Context c){
  // Keep the commands out of translations. Only the user enters the PIN on the PC.
  return String.format(Locale.ROOT,get(c,"pin_ps_steps"),".\\adb.exe devices",
      "(Read-Host \"TV PIN\") | .\\adb.exe shell -T content write --uri content://local.tv.hue.tvapi/pin",
      get(c,"pin_start"));
 }
 static String colourHelp(Context c,boolean airAvailable){
  return get(c,"colour_help")+(airAvailable?" "+get(c,"colour_air_help"):"");
 }
 static String discoveryMessage(Context c){
  return get(c,"native_discovery")+"\n\n"+get(c,"native_v2_help");
 }
 static String get(Context c,String key){String l=c.getResources().getConfiguration().locale.getLanguage();int i="cs".equals(l)?0:"de".equals(l)?2:"fr".equals(l)?3:"es".equals(l)?4:"pl".equals(l)?5:1;return TEXT.get(key)[i];}
 static String[] positions(Context c){String l=c.getResources().getConfiguration().locale.getLanguage();String left="cs".equals(l)?"Vlevo":"de".equals(l)?"Links":"fr".equals(l)?"Gauche":"es".equals(l)?"Izquierda":"pl".equals(l)?"Lewo":"Left";String right="cs".equals(l)?"Vpravo":"de".equals(l)?"Rechts":"fr".equals(l)?"Droite":"es".equals(l)?"Derecha":"pl".equals(l)?"Prawo":"Right";String top="cs".equals(l)?"Nahoře":"de".equals(l)?"Oben":"fr".equals(l)?"Haut":"es".equals(l)?"Arriba":"pl".equals(l)?"Góra":"Top";String bottom="cs".equals(l)?"Dole":"de".equals(l)?"Unten":"fr".equals(l)?"Bas":"es".equals(l)?"Abajo":"pl".equals(l)?"Dół":"Bottom";return new String[]{left+" 1",left+" 2",left+" 3",left+" 4",top,right+" 4",right+" 3",right+" 2",right+" 1",bottom};}
}
