package local.tv.hue;
import android.content.Context;import java.util.*;
final class FeatureStrings {
 static final Map<String,String[]> TEXT=new HashMap<>();static{
  TEXT.put("speakers_intro",new String[]{
   "Televizor synchronizuje LED reproduktorů s Ambilightem i bez Hue Bridge. Připojte TV a reproduktory ke stejné síti Wi-Fi.",
   "The TV syncs the speaker LEDs with Ambilight without a Hue Bridge. Connect the TV and speakers to the same Wi-Fi network.",
   "Der Fernseher synchronisiert die Lautsprecher-LEDs auch ohne Hue Bridge mit Ambilight. Verbinden Sie TV und Lautsprecher mit demselben WLAN.",
   "Le téléviseur synchronise les LED des enceintes avec Ambilight sans pont Hue. Connectez le téléviseur et les enceintes au même réseau Wi-Fi.",
   "El televisor sincroniza los LED de los altavoces con Ambilight sin un Hue Bridge. Conecte el televisor y los altavoces a la misma red Wi-Fi.",
   "Telewizor synchronizuje diody głośników z Ambilight bez mostka Hue. Podłącz telewizor i głośniki do tej samej sieci Wi-Fi."
  });
  TEXT.put("speakers_wifi",new String[]{
   "Při překročení těchto limitů se TAW6205 a TAW6505 nemusí spárovat.\nNázev Wi-Fi (SSID) nejvýše 19 znaků\nHeslo k Wi-Fi nejvýše 19 znaků",
   "Longer names or passwords can prevent TAW6205 and TAW6505 pairing.\nWi-Fi name (SSID) up to 19 characters\nWi-Fi password up to 19 characters",
   "Werden diese Grenzen überschritten, kann die Kopplung von TAW6205 und TAW6505 fehlschlagen.\nWLAN-Name (SSID) maximal 19 Zeichen\nWLAN-Passwort maximal 19 Zeichen",
   "Au-delà de ces limites, le jumelage des TAW6205 et TAW6505 peut échouer.\nNom du réseau Wi-Fi (SSID) de 19 caractères maximum\nMot de passe Wi-Fi de 19 caractères maximum",
   "Si se superan estos límites, la vinculación de los TAW6205 y TAW6505 puede fallar.\nNombre de Wi-Fi (SSID) de hasta 19 caracteres\nContraseña de Wi-Fi de hasta 19 caracteres",
   "Dłuższa nazwa lub hasło mogą uniemożliwić parowanie TAW6205 i TAW6505.\nNazwa sieci Wi-Fi (SSID) do 19 znaków\nHasło Wi-Fi do 19 znaków"
  });
  TEXT.put("speakers_pair",new String[]{
   "Během hledání podržte na každém TAW6205 tlačítko se žárovkou, dokud LED nezačnou žlutě blikat. Vyberte W6205. „Ambilight Air TV“ je virtuální přijímač pro Hue.",
   "During the search, hold the light bulb button on each TAW6205 until the LEDs flash yellow. Select W6205. “Ambilight Air TV” is the virtual receiver for Hue.",
   "Halten Sie während der Suche an jedem TAW6205 die Taste mit der Glühbirne gedrückt, bis die LEDs gelb blinken. Wählen Sie W6205. „Ambilight Air TV“ ist der virtuelle Empfänger für Hue.",
   "Pendant la recherche, maintenez le bouton avec l’ampoule de chaque TAW6205 enfoncé jusqu’à ce que les LED clignotent en jaune. Sélectionnez W6205. « Ambilight Air TV » est le récepteur virtuel pour Hue.",
   "Durante la búsqueda, mantenga pulsado el botón de la bombilla de cada TAW6205 hasta que los LED parpadeen en amarillo. Seleccione W6205. «Ambilight Air TV» es el receptor virtual de Hue.",
   "Podczas wyszukiwania przytrzymaj przycisk z żarówką na każdym TAW6205, aż diody zaczną migać na żółto. Wybierz W6205. „Ambilight Air TV” to wirtualny odbiornik Hue."
  });
  TEXT.put("speakers_open",new String[]{
   "Otevřít bez pomocníka",
   "Open without assistance",
   "Ohne Hilfe öffnen",
   "Ouvrir sans aide",
   "Abrir sin ayuda",
   "Otwórz bez pomocy"
  });
  TEXT.put("speakers_assist",new String[]{
   "Pomoc s ovladačem",
   "Remote control assistance",
   "Fernbedienungshilfe",
   "Aide à la télécommande",
   "Ayuda con el mando",
   "Pomoc w obsłudze pilotem"
  });
  TEXT.put("speakers_assisted_open",new String[]{
   "Otevřít s pomocníkem",
   "Open with assistance",
   "Mit Hilfe öffnen",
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
   "Reagieren die Pfeiltasten oder OK im Philips-Assistenten nicht, können Sie unterstützte Einträge mit der Fernbedienungshilfe auswählen. Sie wirkt nur im Ambilight Air-Assistenten.",
   "Si les flèches ou OK ne répondent pas, l’aide permet de sélectionner les commandes compatibles avec la télécommande. Elle intervient uniquement dans l’assistant Ambilight Air.",
   "Si las flechas o el botón OK no funcionan, la ayuda permite seleccionar las opciones compatibles con el mando. Solo funciona en el asistente de Ambilight Air.",
   "Jeśli strzałki lub OK nie działają, pomocnik umożliwia wybór obsługiwanych opcji za pomocą pilota. Działa tylko w kreatorze Ambilight Air."
  });
  TEXT.put("speakers_enable",new String[]{
   "Ve zpřístupnění zapněte službu „%s“ a vraťte se sem. Po ukončení průvodce se aplikace pokusí službu opět vypnout.",
   "In Accessibility, enable “%s” and return here. The app will try to turn the service off again when you exit the wizard.",
   "Aktivieren Sie „%s“ unter Bedienungshilfen und kehren Sie hierher zurück. Nach dem Verlassen des Assistenten versucht die App, den Dienst wieder auszuschalten.",
   "Dans les réglages d’accessibilité, activez « %s », puis revenez ici. L’application tentera de désactiver le service à la sortie de l’assistant.",
   "En Accesibilidad, active «%s» y vuelva aquí. La aplicación intentará desactivar el servicio al salir del asistente.",
   "W ustawieniach ułatwień dostępu włącz usługę „%s” i wróć tutaj. Po wyjściu z kreatora aplikacja spróbuje wyłączyć usługę."
  });
  TEXT.put("speakers_temporary",new String[]{
   "Pomocník je připraven. Po návratu nebo zrušení se aplikace pokusí službu vypnout.",
   "The helper is ready. The app will try to disable the service when you return or cancel.",
   "Die Hilfe ist bereit. Bei der Rückkehr oder beim Abbrechen versucht die App, den Dienst auszuschalten.",
   "L’aide est prête. L’application tentera de désactiver le service à votre retour ou en cas d’annulation.",
   "La ayuda está lista. La aplicación intentará desactivar el servicio al volver o cancelar.",
   "Pomocnik jest gotowy. Po powrocie lub anulowaniu aplikacja spróbuje wyłączyć usługę."
  });
  TEXT.put("speakers_enabled",new String[]{
   "Služba už byla zapnutá. Po návratu zůstane zapnutá, pomoc s ovládáním skončí.",
   "The service was already enabled. Remote assistance will end when you return and the service will stay enabled.",
   "Der Dienst war bereits aktiviert. Die Fernbedienungshilfe endet bei der Rückkehr. Der Dienst bleibt eingeschaltet.",
   "Le service était déjà activé. À votre retour, l’aide à la télécommande s’arrêtera et le service restera activé.",
   "El servicio ya estaba activo. Al volver, terminará la ayuda con el mando y el servicio seguirá activo.",
   "Usługa była już włączona. Po powrocie pomoc w obsłudze pilotem zakończy się, a usługa pozostanie włączona."
  });
  TEXT.put("speakers_no_access",new String[]{
   "Nastavení zpřístupnění nelze otevřít. Vraťte se zpět a zkuste vstup bez pomocníka.",
   "Accessibility settings could not be opened. Go back and try opening without assistance.",
   "Die Bedienungshilfen konnten nicht geöffnet werden. Gehen Sie zurück und versuchen Sie es ohne Hilfe.",
   "Impossible d’ouvrir les réglages d’accessibilité. Revenez en arrière et essayez sans aide.",
   "No se pueden abrir los ajustes de accesibilidad. Vuelva atrás e inténtelo sin ayuda.",
   "Nie można otworzyć ustawień ułatwień dostępu. Wróć i spróbuj bez pomocy."
  });
  TEXT.put("speakers_missing",new String[]{
   "Nabídku reproduktorů nelze z aplikace otevřít. Zkuste ji vyhledat přímo v nastavení Ambilight na TV.",
   "This app cannot open speaker settings on your TV. Check the TV’s Ambilight menu for this option.",
   "Der Fernseher erlaubt dieser App keinen Zugriff auf die Lautsprechereinstellungen. Prüfen Sie, ob diese im Ambilight-Menü des Fernsehers verfügbar sind.",
   "Ce téléviseur ne permet pas à l’application d’ouvrir les réglages des enceintes. Vérifiez s’ils sont disponibles dans le menu Ambilight du téléviseur.",
   "El televisor no permite abrir los ajustes de los altavoces desde esta aplicación. Compruebe si están disponibles en el menú Ambilight del televisor.",
   "Telewizor nie pozwala tej aplikacji otworzyć ustawień głośników. Sprawdź, czy są dostępne w menu Ambilight w telewizorze."
  });
  TEXT.put("speakers_busy",new String[]{
   "Nejprve dokončete nebo ukončete nastavení Ambilight Air pro Hue. Pak znovu otevřete nabídku reproduktorů.",
   "Finish or exit Ambilight Air setup for Hue first. Then open the speaker menu again.",
   "Schließen Sie zuerst die Einrichtung von Ambilight Air für Hue ab oder beenden Sie sie. Öffnen Sie dann erneut das Lautsprechermenü.",
   "Terminez ou quittez d’abord la configuration d’Ambilight Air pour Hue. Ouvrez ensuite à nouveau le menu des enceintes.",
   "Primero complete o cierre la configuración de Ambilight Air para Hue. Luego vuelva a abrir el menú de los altavoces.",
   "Najpierw dokończ lub zamknij konfigurację Ambilight Air dla Hue. Następnie ponownie otwórz menu głośników."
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
  TEXT.put("tv_pairing",new String[]{"Spárování aplikace s TV","App pairing with TV","App-Kopplung mit dem TV","Association de l’application au TV","Vinculación de la aplicación con el TV","Parowanie aplikacji z telewizorem"});
  TEXT.put("ambilight",new String[]{"Ambilight TV","TV Ambilight","TV-Ambilight","Ambilight du TV","Ambilight del TV","Ambilight TV"});
  TEXT.put("discover_again",new String[]{"Znovu vyhledat můstky","Search again for bridges","Erneut nach Hue-Bridges suchen","Rechercher à nouveau les ponts","Volver a buscar puentes","Wyszukaj mostki ponownie"});
  TEXT.put("discovery_hint",new String[]{"Vyhledáním aktualizujete seznam můstků. Uložený seznam nepotvrzuje jejich aktuální dostupnost. Samotné zadání IP seznam nenaplní.","Search to refresh the Bridge list. Saved results do not confirm current availability. Entering an IP alone does not populate the list.","Die Suche aktualisiert die Hue-Bridge-Liste. Gespeicherte Ergebnisse bestätigen keine aktuelle Erreichbarkeit. Eine IP-Eingabe allein füllt die Liste nicht.","Lancez la recherche pour actualiser la liste des ponts. Les résultats enregistrés ne confirment pas leur disponibilité actuelle. Saisir une IP ne remplit pas la liste.","Busque para actualizar la lista de puentes. Los resultados guardados no confirman su disponibilidad actual. Introducir una IP no llena la lista.","Wyszukiwanie odświeża listę mostków. Zapisane wyniki nie potwierdzają ich bieżącej dostępności. Samo wpisanie adresu IP nie wypełnia listy."});
  TEXT.put("reset_confirm",new String[]{"Vymazat","Reset","Zurücksetzen","Effacer","Borrar","Usuń"});
  TEXT.put("identity_title",new String[]{"Identifikace aplikace na Bridge","App identity on Bridge","App-Identität auf der Hue-Bridge","Identité de l’application sur le pont","Identidad de la aplicación en el puente","Tożsamość aplikacji na mostku"});
  TEXT.put("service_unknown",new String[]{"Nativní služba: stav neověřen","Native service: status unverified","Nativer Philips Hue-Dienst: Status ungeprüft","Service natif : état non vérifié","Servicio nativo: estado sin verificar","Usługa natywna: stan niezweryfikowany"});
  TEXT.put("native_setup_stop_first",new String[]{"Před nastavením můstku a žárovek vypněte nativní synchronizaci a počkejte, až ji TV ukončí.","Before setting up the Bridge and lights, turn off native sync and wait for the TV to finish stopping it.","Schalten Sie die native Synchronisierung aus und warten Sie, bis der Fernseher sie beendet hat. Danach können Sie die Hue-Bridge und Lampen konfigurieren.","Désactivez la synchronisation native et attendez son arrêt sur le téléviseur avant de configurer le pont et les lumières.","Desactiva la sincronización nativa y espera a que el televisor la detenga antes de configurar el puente y las luces.","Przed skonfigurowaniem mostka i świateł wyłącz synchronizację natywną i poczekaj, aż telewizor ją zakończy."});
  TEXT.put("switch_blocked",new String[]{"Přepnutí můstku nelze bezpečně dokončit: nativní služba Philips může použít předchozí adresu. Současná konfigurace zůstala zachována.","Switching Bridges cannot be completed safely: the native Philips service may use the previous address. The current configuration was preserved.","Der Wechsel der Hue-Bridges kann nicht sicher durchgeführt werden: Der native Philips-Dienst verwendet möglicherweise noch die bisherige Adresse. Die aktuelle Konfiguration wurde beibehalten.","Le changement de pont ne peut pas être effectué en toute sécurité : le service Philips peut utiliser l’ancienne adresse. La configuration actuelle est conservée.","No se puede cambiar el puente de forma segura: el servicio Philips puede usar la dirección anterior. Se conservó la configuración actual.","Nie można bezpiecznie przełączyć mostka: natywna usługa Philips może użyć poprzedniego adresu. Obecna konfiguracja została zachowana."});
  TEXT.put("switch_mismatch",new String[]{"Nativní služba Philips změnila adresu nebo identitu můstku. Předchozí konfigurace byla obnovena; synchronizaci ověřte ručně.","The native Philips service changed the Bridge address or identity. The previous configuration was restored; check synchronization manually.","Der Philips-Dienst hat Hue-Bridge-Adresse oder Identität geändert. Die vorherige Konfiguration wurde wiederhergestellt; prüfen Sie die Synchronisierung manuell.","Le service Philips a modifié l’adresse ou l’identité du pont. La configuration précédente a été restaurée ; vérifiez la synchronisation manuellement.","El servicio Philips cambió la dirección o la identidad del puente. Se restauró la configuración anterior; compruebe la sincronización manualmente.","Natywna usługa Philips zmieniła adres lub tożsamość mostka. Przywrócono poprzednią konfigurację; sprawdź synchronizację ręcznie."});
  TEXT.put("state_on",new String[]{"zapnuto","on","Ein","activée","activada","włączona"});
  TEXT.put("state_off",new String[]{"vypnuto","off","Aus","désactivée","desactivada","wyłączona"});
  TEXT.put("advanced",new String[]{"Pokročilé volby","Advanced options","Erweiterte Optionen","Options avancées","Opciones avanzadas","Opcje zaawansowane"});
  TEXT.put("select_bridge",new String[]{"Vyberte nalezený můstek…","Select a discovered Bridge…","Gefundene Hue-Bridge auswählen …","Sélectionnez un pont trouvé…","Seleccione un puente encontrado…","Wybierz znaleziony mostek…"});
  TEXT.put("bridge",new String[]{"Můstek","Bridge","Hue-Bridge","Pont","Puente","Mostek"});
  TEXT.put("stored",new String[]{"uložené oprávnění","saved authorization","gespeicherte Berechtigung","autorisation enregistrée","autorización guardada","zapisane uprawnienie"});
  TEXT.put("not_ready",new String[]{"nenastaveno","not configured","nicht eingerichtet","non configuré","sin configurar","nieskonfigurowane"});
  TEXT.put("permission",new String[]{"Pomocník zpřístupnění","Accessibility helper","Android Bedienungshilfen aktiviert","Service Accessibilité","Asistente de Accesibilidad","Usługa ułatwień dostępu"});
  TEXT.put("ready",new String[]{"připraveno","ready","bereit","prêt","listo","gotowe"});
  TEXT.put("switch",new String[]{"Přepínač synchronizace","Synchronization switch","Ambilight+Hue-Synchronisierung","Commutateur de synchronisation","Interruptor de sincronización","Przełącznik synchronizacji"});
  TEXT.put("active",new String[]{"Nativní služba hlásí aktivní synchronizaci","Native service reports synchronization active","Nativer Philips Hue-Dienst meldet aktive Synchronisierung","Le service natif signale une synchronisation active","El servicio nativo indica sincronización activa","Usługa natywna zgłasza aktywną synchronizację"});
  TEXT.put("inactive",new String[]{"Nativní služba nehlásí aktivní synchronizaci","Native service does not report active synchronization","Nativer Hue-Dienst meldet keine aktive Synchronisierung","Le service natif ne signale pas de synchronisation active","El servicio nativo no indica sincronización activa","Usługa natywna nie zgłasza aktywnej synchronizacji"});
  TEXT.put("unknown",new String[]{"stav neověřen","status unverified","Status ungeprüft","état non vérifié","estado sin verificar","stan niezweryfikowany"});
  TEXT.put("reset",new String[]{"Vymazat nastavení Ambilight + Hue","Reset Ambilight + Hue settings","Ambilight+Hue-Einstellungen zurücksetzen","Réinitialiser Ambilight + Hue","Restablecer Ambilight + Hue","Usuń ustawienia Ambilight + Hue"});
  TEXT.put("reset_help",new String[]{"Vypne synchronizaci a vymaže párování můstku, jeho klíče, výběr a nastavení žárovek i TV API údaje této aplikace. Nemění ostatní nastavení TV. Oprávnění uložená přímo na Hue Bridge zůstanou zachovaná; toto není tovární reset Bridge. Oprávnění pomocníka můžete samostatně vypnout v Usnadnění. Pokračovat?","Stops synchronization and clears native Bridge pairing, keys, light selection/positions and this app’s TV API credentials. Other TV settings are unchanged. Authorizations on the Hue Bridge remain; this is not a Bridge factory reset. You may disable the helper separately in Accessibility. Continue?","Stoppt die Synchronisierung und löscht die native Hue-Bridge-Kopplung, Schlüssel, Hue-Lampenkonfiguration und TV-API-Daten dieser App. Andere TV-Einstellungen bleiben erhalten. Berechtigungen auf der Hue-Bridge bleiben bestehen. Kein Hue-Bridge-Werksreset! Die Android Bedienungshilfe kann separat deaktiviert werden. Fortfahren?","Arrête la synchronisation et efface l’association native du pont, les clés, la configuration des lumières et les identifiants API TV de cette application. Les autres réglages TV et les autorisations sur le pont sont conservés. Ce n’est pas une réinitialisation du pont. Le service Accessibilité peut être désactivé séparément. Continuer ?","Detiene la sincronización y borra la vinculación nativa, claves, configuración de luces y credenciales API TV de esta aplicación. Conserva otros ajustes del TV y las autorizaciones del puente. No restablece el puente de fábrica. El asistente puede desactivarse por separado. ¿Continuar?","Zatrzyma synchronizację i usunie natywne parowanie mostka, klucze, wybór i ustawienia świateł oraz dane TV API tej aplikacji. Pozostałe ustawienia telewizora nie zmienią się. Uprawnienia zapisane na mostku Hue pozostaną; nie jest to reset fabryczny mostka. Usługę ułatwień dostępu można wyłączyć osobno. Kontynuować?"});
  TEXT.put("reset_done",new String[]{"Nastavení bylo vymazáno. Začněte v Nastavit Bridge a žárovky.","Settings reset. Start in Set up Bridge and bulbs.","Einstellungen zurückgesetzt. Mit \"Hue-Bridge und Lampen konfigurieren\" beginnen.","Réglages effacés. Commencez dans Configurer le pont et les ampoules.","Ajustes borrados. Empiece en Configurar puente y bombillas.","Ustawienia usunięto. Zacznij od Skonfiguruj mostek i żarówki."});
  TEXT.put("identity",new String[]{"Při lokálním párování se aplikace hlásí jako ambilight_hue#tv_setup. Záznam s modelem TV může pocházet z původního Philips párování. Podle názvu v cloudovém účtu nelze bezpečně určit, co odstranit.","In your Hue account at account.meethue.com, this app may appear under local network applications as ‘ambilight_hue’. An entry named after your TV model may come from the original Philips pairing. Check before removing an entry, as its name alone does not guarantee which pairing it belongs to.","In Ihrem Hue-Konto unter account.meethue.com wird diese App unter \"Netzwerkbasierte Anwendungen\" als „ambilight_hue“ angezeigt. Ein Eintrag, der nach Ihrem TV-Modell benannt ist, stammt möglicherweise aus der ursprünglichen Philips-Kopplung. Überprüfen Sie dies, bevor Sie einen Eintrag entfernen, da der Name allein keinen Aufschluss darüber gibt, zu welcher Kopplung er gehört.","Association locale : ambilight_hue#tv_setup. Une entrée avec le modèle TV peut provenir de Philips. Le nom dans le compte cloud ne suffit pas pour décider quoi supprimer.","Vinculación local: ambilight_hue#tv_setup. Una entrada con el modelo TV puede proceder de Philips. El nombre en la cuenta no basta para decidir qué borrar.","Na koncie Hue w account.meethue.com aplikacja może figurować wśród lokalnych aplikacji sieciowych jako „ambilight_hue”. Wpis z nazwą modelu telewizora może pochodzić z oryginalnego parowania Philips. Przed usunięciem wpisu sprawdź go; sama nazwa nie określa jednoznacznie parowania."});
 }
 static String get(Context c,String key){String l=c.getResources().getConfiguration().locale.getLanguage();return TEXT.get(key)["cs".equals(l)?0:"de".equals(l)?2:"fr".equals(l)?3:"es".equals(l)?4:"pl".equals(l)?5:1];}
}
