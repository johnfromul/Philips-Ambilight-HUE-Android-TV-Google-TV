package local.tv.hue;
import android.content.Context;import java.util.*;
final class FeatureStrings {
 static final Map<String,String[]> TEXT=new HashMap<>();static{
  TEXT.put("speakers_intro",new String[]{
   "Vestavěné LED těchto reproduktorů mohou ladit s barvami Ambilightu i bez Hue Bridge.",
   "These speakers have built-in LEDs that follow the TV’s Ambilight colours without a Hue Bridge.",
   "Die integrierten LEDs dieser Lautsprecher folgen den Ambilight-Farben auch ohne Hue-Bridge.",
   "Les LED intégrées à ces enceintes reprennent les couleurs d’Ambilight sans pont Hue.",
   "Los LED integrados en estos altavoces siguen los colores de Ambilight sin necesidad de un Hue Bridge.",
   "Wbudowane diody LED tych głośników mogą świecić w kolorach Ambilight bez mostka Hue."
  });
  TEXT.put("speakers_menu",new String[]{
   "U kompatibilních TV Philips z let 2019–2024 najdete tuto volbu v nastavení Ambilightu. U některých Philips Google TV z let 2025–2026 (TPM231WW) ji může původní firmware skrývat.",
   "On compatible Philips TVs from 2019–2024, this option is in Ambilight settings. On some 2025–2026 Philips Google TVs (TPM231WW), the original firmware may hide it.",
   "Bei kompatiblen Philips-Fernsehern von 2019–2024 finden Sie die Option in den Ambilight-Einstellungen. Bei manchen Philips Google TVs von 2025–2026 (Firmware TPM231WW) kann die Originalfirmware sie ausblenden.",
   "Sur les téléviseurs Philips compatibles de 2019 à 2024, cette option se trouve dans les réglages Ambilight. Sur certains modèles Google TV de 2025 et 2026 (TPM231WW), le micrologiciel d’origine peut la masquer.",
   "En los televisores Philips compatibles de 2019 a 2024, la opción está en los ajustes de Ambilight. En algunos Philips Google TV de 2025 a 2026 (TPM231WW), el firmware original puede ocultarla.",
   "W zgodnych telewizorach Philips z lat 2019–2024 ta opcja jest w ustawieniach Ambilight. W niektórych modelach Philips Google TV z lat 2025–2026 (TPM231WW) fabryczne oprogramowanie może ją ukrywać."
  });
  TEXT.put("speakers_shortcut",new String[]{
   "Pokud to TV podporuje, tlačítkem „%s“ otevřete přímo průvodce Philips.",
   "On supported TVs, select “%s” to open the Philips setup wizard directly.",
   "Wählen Sie auf unterstützten Fernsehern „%s“, um den Philips-Einrichtungsassistenten direkt zu öffnen.",
   "Sur les téléviseurs compatibles, sélectionnez « %s » pour ouvrir directement l’assistant Philips.",
   "En televisores compatibles, seleccione «%s» para abrir directamente el asistente de configuración de Philips.",
   "Na obsługiwanych telewizorach wybierz „%s”, aby otworzyć bezpośrednio kreator konfiguracji Philips."
  });
  TEXT.put("speakers_wifi",new String[]{
   "U W6205 a W6505 může příliš dlouhý název sítě nebo heslo bránit párování. Pokud se nedaří spárovat FS1, zkontrolujte délku obou údajů.\nNázev Wi-Fi (SSID) nejvýše 19 znaků\nHeslo k Wi-Fi nejvýše 19 znaků",
   "Long names or passwords can prevent pairing on W6205 and W6505. If FS1 pairing fails, check both lengths.\nWi-Fi name (SSID) up to 19 characters\nWi-Fi password up to 19 characters",
   "Lange Namen oder Passwörter können die Kopplung von W6205 und W6505 verhindern. Prüfen Sie bei Problemen mit dem FS1 ebenfalls beide Längen.\nWLAN-Name (SSID) maximal 19 Zeichen\nWLAN-Passwort maximal 19 Zeichen",
   "Un nom de réseau ou un mot de passe trop long peut empêcher l’association des W6205 et W6505. En cas d’échec avec la FS1, vérifiez aussi ces deux longueurs.\nNom du réseau Wi-Fi (SSID) – 19 caractères maximum\nMot de passe Wi-Fi – 19 caractères maximum",
   "Si el nombre o la contraseña son demasiado largos, el W6205 y el W6505 pueden no vincularse. Si falla el FS1, compruebe también ambas longitudes.\nNombre de Wi-Fi (SSID) de hasta 19 caracteres\nContraseña de Wi-Fi de hasta 19 caracteres",
   "Zbyt długa nazwa sieci lub hasło mogą uniemożliwić parowanie W6205 i W6505. W razie problemów z FS1 również sprawdź obie długości.\nNazwa sieci Wi-Fi (SSID) do 19 znaków\nHasło Wi-Fi do 19 znaków"
  });
  TEXT.put("speakers_pair",new String[]{
   "Připojte TV a reproduktory ke stejné Wi-Fi. Při hledání podle pokynů TV podržte tlačítko osvětlení na každém reproduktoru. Vyberte svůj reproduktor. „Ambilight Air TV“ je virtuální přijímač, který tato aplikace používá k synchronizaci světel Hue.",
   "Connect the TV and speakers to the same Wi-Fi. During the search, follow the TV prompts and hold the lighting button on each speaker. Select your speaker. “Ambilight Air TV” is the virtual receiver for Hue synchronization with this app.",
   "Verbinden Sie Fernseher und Lautsprecher mit demselben WLAN. Halten Sie bei der Suche nach Aufforderung die Lampentaste an jedem Lautsprecher gedrückt. Wählen Sie Ihren Lautsprecher aus. „Ambilight Air TV“ ist der virtuelle Empfänger, mit dem diese App Ihre Hue-Lampen synchronisiert.",
   "Connectez le téléviseur et les enceintes au même réseau Wi-Fi. Pendant la recherche, suivez les instructions du téléviseur et maintenez enfoncé le bouton d’éclairage de chaque enceinte. Sélectionnez votre enceinte. « Ambilight Air TV » est le récepteur virtuel de cette application pour la synchronisation Hue.",
   "Conecte el televisor y los altavoces a la misma red Wi-Fi. Durante la búsqueda, mantenga pulsado el botón de luz de cada altavoz cuando lo pida el televisor. Seleccione su altavoz. «Ambilight Air TV» es el receptor virtual que usa esta aplicación para sincronizar las luces Hue.",
   "Połącz telewizor i głośniki z tą samą siecią Wi-Fi. Podczas wyszukiwania przytrzymaj przycisk oświetlenia na każdym głośniku zgodnie z instrukcjami na ekranie. Wybierz swój głośnik. „Ambilight Air TV” to wirtualny odbiornik, którego ta aplikacja używa do synchronizacji świateł Hue."
  });
  TEXT.put("speakers_open",new String[]{
   "Otevřít bez pomocníka (Doporučeno)",
   "Open without assistance (Recommended)",
   "Ohne Bedienungshilfe öffnen (Empfohlen)",
   "Ouvrir sans l’aide (recommandé)",
   "Abrir sin ayuda (Recomendado)",
   "Otwórz bez pomocy (Zalecane)"
  });
  TEXT.put("speakers_assist",new String[]{
   "Pomoc s ovladačem",
   "Remote control assistance",
   "Hilfe für die Fernbedienung",
   "Aide à la télécommande",
   "Ayuda con el mando",
   "Pomoc w obsłudze pilotem"
  });
  TEXT.put("speakers_assisted_open",new String[]{
   "Otevřít s pomocníkem",
   "Open with assistance",
   "Mit Bedienungshilfe öffnen",
   "Ouvrir avec l’aide",
   "Abrir con ayuda",
   "Otwórz z pomocą"
  });
  TEXT.put("speakers_access",new String[]{
   "Otevřít zpřístupnění",
   "Open Accessibility settings",
   "Bedienungshilfen öffnen",
   "Ouvrir les réglages d’accessibilité",
   "Abrir ajustes de accesibilidad",
   "Otwórz ustawienia ułatwień dostępu"
  });
  TEXT.put("speakers_help",new String[]{
   "Pokud v průvodci Philips nereagují šipky nebo OK, pomocník umožní ovládat podporované položky dálkovým ovladačem. Funguje jen v průvodci Ambilight Air.",
   "If the arrows or OK do not work in the Philips wizard, the helper makes supported controls selectable with the remote. It works only in the Ambilight Air wizard.",
   "Reagieren die Pfeiltasten oder OK im Philips-Assistenten nicht, können die Bedienungshilfen unterstützte Menüeinträge mit der Fernbedienung erreichbar machen. Sie sind nur im Ambilight Air-Assistenten aktiv.",
   "Si les flèches ou OK ne fonctionnent pas dans l’assistant Philips, l’aide permet à la télécommande de sélectionner les éléments pris en charge. Elle fonctionne uniquement dans l’assistant Ambilight Air.",
   "Si las flechas o el botón OK no funcionan, la ayuda permite seleccionar las opciones compatibles con el mando. Solo funciona en el asistente de Ambilight Air.",
   "Jeśli strzałki lub OK nie działają, pomocnik umożliwia wybór obsługiwanych opcji za pomocą pilota. Działa tylko w kreatorze Ambilight Air."
  });
  TEXT.put("speakers_enable",new String[]{
   "Ve zpřístupnění zapněte službu „%s“ a vraťte se sem. Po ukončení průvodce se aplikace pokusí službu opět vypnout.",
   "In Accessibility, enable “%s” and return here. The app will try to turn the service off again when you exit the wizard.",
   "Aktivieren Sie „%s“ unter Bedienungshilfen und kehren Sie hierher zurück. Nach dem Verlassen des Assistenten versucht die App, die Bedienungshilfe wieder auszuschalten.",
   "Dans les réglages d’accessibilité, activez « %s », puis revenez ici. L’application tentera de désactiver le service à la sortie de l’assistant.",
   "En Accesibilidad, active «%s» y vuelva aquí. La aplicación intentará desactivar el servicio al salir del asistente.",
   "W ustawieniach ułatwień dostępu włącz usługę „%s” i wróć tutaj. Po wyjściu z kreatora aplikacja spróbuje wyłączyć usługę."
  });
  TEXT.put("speakers_temporary",new String[]{
   "Pomocník je připraven. Po návratu nebo zrušení se aplikace pokusí službu vypnout.",
   "The helper is ready. The app will try to disable the service when you return or cancel.",
   "Die Bedienungshilfe ist bereit. Bei der Rückkehr oder beim Abbrechen versucht die App, die Bedienungshilfe auszuschalten.",
   "L’aide est prête. L’application tentera de désactiver le service à votre retour ou en cas d’annulation.",
   "La ayuda está lista. La aplicación intentará desactivar el servicio al volver o cancelar.",
   "Pomocnik jest gotowy. Po powrocie lub anulowaniu aplikacja spróbuje wyłączyć usługę."
  });
  TEXT.put("speakers_enabled",new String[]{
   "Po návratu skončí pomoc s ovladačem. Služba zpřístupnění byla zapnutá už předtím, proto ji necháme zapnutou.",
   "Remote assistance ends when you return. The accessibility service was already on, so it will stay enabled.",
   "Bei der Rückkehr endet die Hilfe für die Fernbedienung. Der Bedienungshilfedienst war schon vorher aktiviert und bleibt eingeschaltet.",
   "L’aide à la télécommande prend fin à votre retour. Le service d’accessibilité était déjà activé et le restera.",
   "La ayuda para el mando termina al volver. El servicio de accesibilidad ya estaba activo y seguirá activado.",
   "Po powrocie pomoc w obsłudze pilota zakończy się. Usługa ułatwień dostępu była wcześniej włączona i pozostanie aktywna."
  });
  TEXT.put("speakers_no_access",new String[]{
   "Nastavení zpřístupnění nelze otevřít. Vraťte se zpět a zkuste vstup bez pomocníka.",
   "Accessibility settings could not be opened. Go back and try opening without assistance.",
   "Die Bedienungshilfen konnten nicht geöffnet werden. Gehen Sie zurück und versuchen Sie es ohne Bedienungshilfe.",
   "Impossible d’ouvrir les réglages d’accessibilité. Revenez en arrière et essayez sans l’aide.",
   "No se pueden abrir los ajustes de accesibilidad. Vuelva atrás e inténtelo sin ayuda.",
   "Nie można otworzyć ustawień ułatwień dostępu. Wróć i spróbuj bez pomocy."
  });
  TEXT.put("speakers_missing",new String[]{
   "Aplikaci se na této TV nepodařilo otevřít nabídku Philips. Zkontrolujte nastavení Ambilightu v TV.",
   "This app could not open the Philips menu on this TV. Check the TV’s Ambilight settings.",
   "Diese App konnte das Philips-Menü auf diesem Fernseher nicht öffnen. Prüfen Sie die Ambilight-Einstellungen des Fernsehers.",
   "L’application n’a pas pu ouvrir le menu Philips sur ce téléviseur. Vérifiez les réglages Ambilight du téléviseur.",
   "La aplicación no pudo abrir el menú de Philips en este televisor. Compruebe los ajustes de Ambilight del televisor.",
   "Aplikacja nie mogła otworzyć menu Philips na tym telewizorze. Sprawdź ustawienia Ambilight w telewizorze."
  });
  TEXT.put("speakers_busy",new String[]{
   "Nejdřív dokončete nebo ukončete nastavení virtuálního přijímače „Ambilight Air TV“. Pak znovu otevřete nabídku reproduktorů.",
   "Finish or exit setup for the “Ambilight Air TV” virtual receiver first. Then reopen the speaker menu.",
   "Beenden Sie zuerst die Einrichtung des virtuellen Empfängers „Ambilight Air TV“. Öffnen Sie dann erneut das Lautsprechermenü.",
   "Terminez ou quittez la configuration du récepteur virtuel « Ambilight Air TV », puis rouvrez le menu des enceintes.",
   "Finaliza o cierra la configuración del receptor virtual «Ambilight Air TV». Después vuelve a abrir el menú de altavoces.",
   "Zakończ konfigurację wirtualnego odbiornika „Ambilight Air TV”, a następnie ponownie otwórz menu głośników."
  });
  TEXT.put("native_mode",new String[]{"nativní režim","native mode","nativer Modus","mode natif","modo nativo","tryb natywny"});
  TEXT.put("native_resume",new String[]{
   "Obnovení nativní synchronizace Hue",
   "Resuming native Hue synchronization",
   "Native Hue-Synchronisierung wird fortgesetzt",
   "Reprise de la synchronisation Hue native",
   "Reanudando la sincronización nativa de Hue",
   "Wznawianie natywnej synchronizacji Hue"
  });
  TEXT.put("tv_pairing",new String[]{"Spárování aplikace s TV","App pairing with TV","App-Kopplung mit dem TV","Association de l’application au téléviseur","Vinculación de la aplicación con el TV","Parowanie aplikacji z telewizorem"});
  TEXT.put("ambilight",new String[]{"Ambilight TV","TV Ambilight","TV-Ambilight","Ambilight du téléviseur","Ambilight del TV","Ambilight TV"});
  TEXT.put("discover_again",new String[]{"Znovu vyhledat můstky","Search again for bridges","Erneut nach Hue-Bridges suchen","Rechercher à nouveau les ponts","Volver a buscar puentes","Wyszukaj mostki ponownie"});
  TEXT.put("discovery_hint",new String[]{"Vyhledáním aktualizujete seznam můstků. Uložený seznam nepotvrzuje jejich aktuální dostupnost. Samotné zadání IP seznam nenaplní.","Search to refresh the Bridge list. Saved results do not confirm current availability. Entering an IP alone does not populate the list.","Die Suche aktualisiert die Hue-Bridge-Liste. Gespeicherte Ergebnisse bestätigen keine aktuelle Erreichbarkeit. Eine IP-Eingabe allein füllt die Liste nicht.","Lancez la recherche pour actualiser la liste des ponts. Les résultats enregistrés ne confirment pas leur disponibilité actuelle. La saisie d’une adresse IP ne remplit pas la liste.","Busque para actualizar la lista de puentes. Los resultados guardados no confirman su disponibilidad actual. Introducir una IP no llena la lista.","Wyszukiwanie odświeża listę mostków. Zapisane wyniki nie potwierdzają ich bieżącej dostępności. Samo wpisanie adresu IP nie wypełnia listy."});
  TEXT.put("reset_confirm",new String[]{"Vymazat","Reset","Zurücksetzen","Réinitialiser","Borrar","Usuń"});
  TEXT.put("identity_title",new String[]{"Identifikace aplikace na Bridge","App identity on Bridge","App-Identität auf der Hue-Bridge","Identité de l’application sur le pont","Identidad de la aplicación en el puente","Tożsamość aplikacji na mostku"});
  TEXT.put("service_unknown",new String[]{"Nativní služba: stav neověřen","Native service: status unverified","Nativer Philips Hue-Dienst: Status ungeprüft","Service natif : état non vérifié","Servicio nativo: estado sin verificar","Usługa natywna: stan niezweryfikowany"});
  TEXT.put("native_setup_stop_first",new String[]{"Před nastavením můstku a žárovek vypněte nativní synchronizaci a počkejte, až ji TV ukončí.","Before setting up the Bridge and lights, turn off native sync and wait for the TV to finish stopping it.","Schalten Sie die native Synchronisierung aus und warten Sie, bis der Fernseher sie beendet hat. Danach können Sie die Hue-Bridge und Lampen konfigurieren.","Désactivez la synchronisation native et attendez son arrêt sur le téléviseur avant de configurer le pont et les lampes.","Desactiva la sincronización nativa y espera a que el televisor la detenga antes de configurar el puente y las luces.","Przed skonfigurowaniem mostka i świateł wyłącz synchronizację natywną i poczekaj, aż telewizor ją zakończy."});
  TEXT.put("switch_blocked",new String[]{
   "TV má v nativním režimu uložený jiný můstek. Přepnutí se nepodařilo ověřit, proto se výběr světel neuložil. Zkontrolujte původní můstek v nabídce Native. Pro jiný můstek použijte Přímou synchronizaci.",
   "The TV has a different Bridge saved for native sync. The switch could not be verified, so the light selection was not saved. Check the original Bridge in Native Mode. To use a different Bridge, choose Direct Sync.",
   "Im nativen Modus ist eine andere Hue Bridge gespeichert. Der Wechsel konnte nicht bestätigt werden. Die Lampenauswahl wurde daher nicht gespeichert. Prüfen Sie die bisherige Bridge im nativen Modus. Verwenden Sie für eine andere Bridge die direkte Synchronisierung.",
   "Un autre pont est enregistré en mode natif. Le changement de pont n’a pas pu être vérifié : la sélection des lampes n’a donc pas été enregistrée. Vérifiez le pont d’origine en mode natif. Pour utiliser un autre pont, choisissez la synchronisation directe.",
   "El modo nativo tiene guardado otro puente. No se pudo confirmar el cambio y no se guardó la selección de luces. Compruebe el puente original en el modo nativo. Para usar otro puente, elija la sincronización directa.",
   "W trybie natywnym zapisano inny mostek. Nie udało się potwierdzić zmiany, więc nie zapisano wyboru lamp. Sprawdź poprzedni mostek w trybie natywnym. Aby użyć innego mostka, wybierz synchronizację bezpośrednią."
  });
  TEXT.put("native_reload",new String[]{
   "Nastavení v TV se mezitím změnilo. Otevřete nastavení můstku znovu, zkontrolujte výběr světel a zkuste uložit znovu.",
   "The TV settings changed during setup. Reopen Bridge setup, check the selected lights and try saving again.",
   "Die TV-Einstellungen wurden zwischenzeitlich geändert. Öffnen Sie die Hue-Bridge-Einrichtung erneut, prüfen Sie die Lampenauswahl und speichern Sie noch einmal.",
   "Les réglages du téléviseur ont changé entre-temps. Rouvrez la configuration du pont, vérifiez les lampes sélectionnées et enregistrez à nouveau.",
   "Los ajustes del televisor han cambiado. Vuelva a abrir los ajustes del puente, compruebe las luces seleccionadas e intente guardar de nuevo.",
   "Ustawienia telewizora zmieniły się. Otwórz ponownie ustawienia mostka, sprawdź wybrane lampy i spróbuj ponownie zapisać."
  });
  TEXT.put("native_save_help",new String[]{
   "Zkontrolujte připojení TV a můstku. Pokud se chyba opakuje, exportujte diagnostiku v Pokročilém nastavení a přiložte toto ID.",
   "Check the TV and Bridge connections. If this happens again, export diagnostics from Advanced settings and include this ID.",
   "Prüfen Sie die Verbindung zum Fernseher und zur Hue-Bridge. Tritt der Fehler erneut auf, exportieren Sie die Diagnosedaten in den \"Erweiterten Einstellungen\" und geben Sie diese ID mit an.",
   "Vérifiez les connexions du téléviseur et du pont. Si le problème persiste, exportez le diagnostic depuis les paramètres avancés et joignez cet identifiant.",
   "Compruebe las conexiones del televisor y del puente. Si se repite el error, exporte el diagnóstico desde los ajustes avanzados e incluya este ID.",
   "Sprawdź połączenie z telewizorem i mostkiem. Jeśli błąd się powtórzy, wyeksportuj diagnostykę w ustawieniach zaawansowanych i dołącz ten identyfikator."
  });
  TEXT.put("speakers_native",new String[]{
   "Otevření nastavení reproduktorů může přerušit nativní synchronizaci Hue. Nejprve ji zastavte v nativním režimu a potom se sem vraťte.",
   "Opening speaker settings may interrupt native Hue sync. Stop sync in Native Mode first, then return here.",
   "Das Öffnen der Lautsprechereinstellungen kann die native Hue-Synchronisierung unterbrechen. Beenden Sie zuerst die Synchronisierung im nativen Modus und kehren Sie dann hierher zurück.",
   "L’ouverture des réglages des enceintes peut interrompre la synchronisation Hue native. Arrêtez le mode natif d’abord, puis revenez ici.",
   "Abrir los ajustes de los altavoces puede interrumpir la sincronización nativa de Hue. Deténgala en el modo nativo y vuelva aquí.",
   "Otwarcie ustawień głośników może przerwać natywną synchronizację Hue. Najpierw zatrzymaj synchronizację w trybie natywnym, a następnie wróć tutaj."
  });
  TEXT.put("eco_off",new String[]{
   "Obrazovka i Ambilight jsou vypnuté. Služba Philips může dál řídit světla Hue.",
   "The screen and Ambilight are off. The Philips service may still control your Hue lights.",
   "Bildschirm und Ambilight sind ausgeschaltet. Der Philips-Dienst kann die Hue-Lampen weiterhin steuern.",
   "L’écran et Ambilight sont éteints. Le service Philips peut encore piloter vos lampes Hue.",
   "La pantalla y Ambilight están apagados. El servicio de Philips puede seguir controlando las luces Hue.",
   "Ekran i Ambilight są wyłączone. Usługa Philips może nadal sterować lampami Hue."
  });
  TEXT.put("switch_mismatch",new String[]{"Nativní služba Philips změnila adresu nebo identitu můstku. Předchozí konfigurace byla obnovena; synchronizaci ověřte ručně.","The native Philips service changed the Bridge address or identity. The previous configuration was restored; check synchronization manually.","Der Philips-Dienst hat Hue-Bridge-Adresse oder Identität geändert. Die vorherige Konfiguration wurde wiederhergestellt; prüfen Sie die Synchronisierung manuell.","Le service Philips a modifié l’adresse ou l’identité du pont. La configuration précédente a été restaurée ; vérifiez la synchronisation manuellement.","El servicio Philips cambió la dirección o la identidad del puente. Se restauró la configuración anterior; compruebe la sincronización manualmente.","Natywna usługa Philips zmieniła adres lub tożsamość mostka. Przywrócono poprzednią konfigurację; sprawdź synchronizację ręcznie."});
  TEXT.put("state_on",new String[]{"zapnuto","on","Ein","activé","activada","włączona"});
  TEXT.put("state_off",new String[]{"vypnuto","off","Aus","désactivé","desactivada","wyłączona"});
  TEXT.put("advanced",new String[]{"Pokročilé volby","Advanced options","Erweiterte Optionen","Options avancées","Opciones avanzadas","Opcje zaawansowane"});
  TEXT.put("select_bridge",new String[]{"Vyberte nalezený můstek…","Select a discovered Bridge…","Gefundene Hue-Bridge auswählen …","Sélectionnez un pont détecté…","Seleccione un puente encontrado…","Wybierz znaleziony mostek…"});
  TEXT.put("bridge",new String[]{"Můstek","Bridge","Hue-Bridge","Pont","Puente","Mostek"});
  TEXT.put("stored",new String[]{"uložené oprávnění","saved authorization","gespeicherte Berechtigung","autorisation enregistrée","autorización guardada","zapisane uprawnienie"});
  TEXT.put("not_ready",new String[]{"nenastaveno","not configured","nicht eingerichtet","à configurer","sin configurar","nieskonfigurowane"});
  TEXT.put("permission",new String[]{"Pomocník zpřístupnění","Accessibility helper","Android Bedienungshilfen aktiviert","Service d’accessibilité","Asistente de Accesibilidad","Usługa ułatwień dostępu"});
  TEXT.put("ready",new String[]{"připraveno","ready","bereit","prêt","listo","gotowe"});
  TEXT.put("switch",new String[]{"Přepínač synchronizace","Synchronization switch","Ambilight+Hue-Synchronisierung","Commutateur de synchronisation","Interruptor de sincronización","Przełącznik synchronizacji"});
  TEXT.put("active",new String[]{"Nativní služba hlásí aktivní synchronizaci","Native service reports synchronization active","Nativer Philips Hue-Dienst meldet aktive Synchronisierung","Le service natif signale une synchronisation active","El servicio nativo indica sincronización activa","Usługa natywna zgłasza aktywną synchronizację"});
  TEXT.put("inactive",new String[]{"Nativní služba nehlásí aktivní synchronizaci","Native service does not report active synchronization","Nativer Hue-Dienst meldet keine aktive Synchronisierung","Le service natif ne signale pas de synchronisation active","El servicio nativo no indica sincronización activa","Usługa natywna nie zgłasza aktywnej synchronizacji"});
  TEXT.put("unknown",new String[]{"stav neověřen","status unverified","Status ungeprüft","état non vérifié","estado sin verificar","stan niezweryfikowany"});
  TEXT.put("reset",new String[]{"Vymazat nastavení Ambilight + Hue","Reset Ambilight + Hue settings","Ambilight+Hue-Einstellungen zurücksetzen","Réinitialiser Ambilight + Hue","Restablecer Ambilight + Hue","Usuń ustawienia Ambilight + Hue"});
  TEXT.put("reset_help",new String[]{"Vypne synchronizaci a vymaže párování můstku, jeho klíče, výběr a nastavení žárovek i TV API údaje této aplikace. Nemění ostatní nastavení TV. Oprávnění uložená přímo na Hue Bridge zůstanou zachovaná; toto není tovární reset Bridge. Oprávnění pomocníka můžete samostatně vypnout v Usnadnění. Pokračovat?","Stops synchronization and clears native Bridge pairing, keys, light selection/positions and this app’s TV API credentials. Other TV settings are unchanged. Authorizations on the Hue Bridge remain; this is not a Bridge factory reset. You may disable the helper separately in Accessibility. Continue?","Stoppt die Synchronisierung und löscht die native Hue-Bridge-Kopplung, Schlüssel, Hue-Lampenkonfiguration und TV-API-Daten dieser App. Andere TV-Einstellungen bleiben erhalten. Berechtigungen auf der Hue-Bridge bleiben bestehen. Kein Hue-Bridge-Werksreset! Die Android Bedienungshilfe kann separat deaktiviert werden. Fortfahren?","Arrête la synchronisation et efface l’association native du pont, les clés, la configuration des lampes et les identifiants API TV de cette application. Les autres réglages du téléviseur et les autorisations sur le pont sont conservés. Ce n’est pas une réinitialisation du pont. Le service d’accessibilité peut être désactivé séparément. Continuer ?","Detiene la sincronización y borra la vinculación nativa, claves, configuración de luces y credenciales API TV de esta aplicación. Conserva otros ajustes del TV y las autorizaciones del puente. No restablece el puente de fábrica. El asistente puede desactivarse por separado. ¿Continuar?","Zatrzyma synchronizację i usunie natywne parowanie mostka, klucze, wybór i ustawienia świateł oraz dane TV API tej aplikacji. Pozostałe ustawienia telewizora nie zmienią się. Uprawnienia zapisane na mostku Hue pozostaną; nie jest to reset fabryczny mostka. Usługę ułatwień dostępu można wyłączyć osobno. Kontynuować?"});
  TEXT.put("reset_done",new String[]{"Nastavení bylo vymazáno. Začněte v Nastavit Bridge a žárovky.","Settings reset. Start in Set up Bridge and bulbs.","Einstellungen zurückgesetzt. Mit \"Hue-Bridge und Lampen konfigurieren\" beginnen.","Réglages réinitialisés. Commencez par Configurer le pont et les lampes.","Ajustes borrados. Empiece en Configurar puente y bombillas.","Ustawienia usunięto. Zacznij od Skonfiguruj mostek i żarówki."});
  TEXT.put("identity",new String[]{"Při lokálním párování se aplikace hlásí jako ambilight_hue#tv_setup. Záznam s modelem TV může pocházet z původního Philips párování. Podle názvu v cloudovém účtu nelze bezpečně určit, co odstranit.","In your Hue account at account.meethue.com, this app may appear under local network applications as ‘ambilight_hue’. An entry named after your TV model may come from the original Philips pairing. Check before removing an entry, as its name alone does not guarantee which pairing it belongs to.","In Ihrem Hue-Konto unter account.meethue.com wird diese App unter \"Netzwerkbasierte Anwendungen\" als „ambilight_hue“ angezeigt. Ein Eintrag, der nach Ihrem TV-Modell benannt ist, stammt möglicherweise aus der ursprünglichen Philips-Kopplung. Überprüfen Sie dies, bevor Sie einen Eintrag entfernen, da der Name allein keinen Aufschluss darüber gibt, zu welcher Kopplung er gehört.","Dans votre compte Hue, sur account.meethue.com, cette application peut apparaître parmi les applications du réseau local sous le nom « ambilight_hue ». Une entrée portant le nom du modèle de votre téléviseur peut provenir de l’association Philips d’origine. Vérifiez avant de supprimer une entrée : son nom seul ne permet pas de savoir avec certitude à quelle association elle correspond.","Vinculación local: ambilight_hue#tv_setup. Una entrada con el modelo TV puede proceder de Philips. El nombre en la cuenta no basta para decidir qué borrar.","Na koncie Hue w account.meethue.com aplikacja może figurować wśród lokalnych aplikacji sieciowych jako „ambilight_hue”. Wpis z nazwą modelu telewizora może pochodzić z oryginalnego parowania Philips. Przed usunięciem wpisu sprawdź go; sama nazwa nie określa jednoznacznie parowania."});
 }
 static String get(Context c,String key){String l=c.getResources().getConfiguration().locale.getLanguage();return TEXT.get(key)["cs".equals(l)?0:"de".equals(l)?2:"fr".equals(l)?3:"es".equals(l)?4:"pl".equals(l)?5:1];}
}
