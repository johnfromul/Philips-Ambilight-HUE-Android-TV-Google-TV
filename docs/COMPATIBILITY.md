# Compatibility

Compatibility depends on the Philips Android TV or Google TV firmware and the selected sync mode. Titan OS is unsupported.

## Direct Sync in 1.15

Direct Sync has been tested on the OLED808 and OLED909 (TPM231WW) and the 55POS901F/12 (QM161E). On the POS901F running QM161E.0.26.70.1, test40 used JointSpace measured in Automatic mode and stopped Direct Sync when the original Philips Ambilight + Hue was enabled. These results apply to the tested configurations.

## Native mode in 1.15

During development on OLED808 and OLED909 with TPM231WW firmware ending in .214, the original Philips service could stall during V2 discovery with another Bridge online. See the [two-Bridge instructions](RELEASE-1.15.md). Test50 on the OLED909 verified a V2 restart after a rejected Pro selection with the Hue module disabled. Older TVs such as the POS901F use their original Philips setup for native operation.

Use Direct Sync with HTTPS for Bridge Pro on a stock TV. Native Pro requires confirmation from a compatible module on a rooted TV. Standby and Ambilight Air behaviour depend on TV firmware and power settings.

## Community reports

| Philips TV | Firmware | Confirmed Hue light sync |
| --- | --- | --- |
| 65PUS7303/12 | TPM171E_R.107.001.143.000 | Android 8, test52, Bridge Pro (BSB003) and JointSpace. Direct Sync started with three separate areas containing three Play bars, one Infuse and two Hue E27 colour lamps respectively. |
| 55OLED854/12 | TPM191E_R.211.000.103.000 | Android 12, test52, Bridge Pro (BSB003) and JointSpace Measured. Direct Sync continued with four available lamps after one of the five was reported offline. |
| OLED806 | TPM211EA_R101.001.005.115 | [Manuel][806] confirmed Direct Sync with Bridge Pro using [JointSpace Automatic][806-settings]. His V2 ran separately through Home Assistant. |
| 65OLED809 | TPM231WW, exact build not reported | [Tomasz][809] confirmed native mode with 10 lights on a standard white Hue Bridge. He did not specify the exact Bridge model. |

The 65PUS7303/12 and 55OLED854/12 reported 4/9/4/0 and 3/7/3/0 zones respectively (left/top/right/bottom). These test52 reports predate the [virtual bottom position in test54](DIRECT-SYNC.md#virtual-bottom-position-in-test54). The OLED854 also reported three failed previews for an off lamp at 0% brightness. The fix introduced in test53 is included in test54. Both changes still need confirmation on the affected TVs.

### OLED810 with Hue lights

A [48OLED810/12 owner](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/issues/2) reported working Direct Sync via Air with five Hue lights on a Bridge V2 using 1.15, with two unexpected stops. The [test51 release notes](RELEASE-1.15.1-test51.md) describe the checks based on those reports. Confirmation on the affected TV is pending.

## OLED810 and TAW6205 speaker LEDs

[Thomas][thomas] and [Steini][steini] originally reported duplicate “LED 2” entries on the OLED810. In a follow-up test, Steini opened the hidden Philips menu using a separate shortcut app. After shortening his Wi-Fi network name, the TV listed two physical W6205 speakers under LED 1 and LED 2. He reported that Ambilight worked with the home cinema setup and still worked after restarting. We have no follow-up result from Thomas.

**test54** uses the same [Philips settings shortcut](AIR-SETUP.md#philips-wireless-home-speakers). The TV handles speaker discovery and LED control. The tester also opened the integrated menu without assistance and selected two W6205 speaker LEDs. Both worked, although the TV later marked one unavailable for brightness changes. Simultaneous operation with Hue lights remains unverified.

[806]: https://toengel.net/philipsblog/supportforum/topic/philips-google-tv-ambilighthue-ist-zurueck-tpm231ww-hue-bridge-pro-https-und-vieles-mehr/#post-221248
[806-settings]: https://toengel.net/philipsblog/supportforum/topic/philips-google-tv-ambilighthue-ist-zurueck-tpm231ww-hue-bridge-pro-https-und-vieles-mehr/#post-221253
[809]: https://toengel.net/philipsblog/supportforum/topic/philips-google-tv-ambilighthue-ist-zurueck-tpm231ww-hue-bridge-pro-https-und-vieles-mehr/#post-221247
[thomas]: https://toengel.net/philipsblog/supportforum/topic/philips-google-tv-ambilighthue-ist-zurueck-tpm231ww-hue-bridge-pro-https-und-vieles-mehr/#post-221258
[steini]: https://toengel.net/philipsblog/supportforum/topic/philips-google-tv-ambilighthue-ist-zurueck-tpm231ww-hue-bridge-pro-https-und-vieles-mehr/#post-221260

## Earlier Philips native integration · 1.12

The original setup uses the Philips Hue provider, LinkService, native HueService and TV API on compatible TPM231WW TVs.

| TV | Firmware | Evidence |
| --- | --- | --- |
| Philips 65OLED909 | TPM231WW_R.201.100.146.220, build 3000428 | Owner’s TV; rootless clean setup, local TV pairing, two-lamp red/blue sync |
| Philips OLED808 | TPM231WW_R.201.100.228.212 | Alex’s report: fixed multilingual PIN capture works; Bridge pairing, lamp setup and synchronization work |

For version 1.12, testing covered the two configurations above. Compatibility can vary by firmware revision.

Alex also confirmed on his OLED808 that the original lamp state returns when the TV is switched off and synchronization resumes when it is switched on. These observations depend on his saved native settings and firmware; they are not guaranteed for every model or every standby/power-loss scenario.

Testing for version 1.12 covered Hue Bridge V2. Bridge Pro was unverified for that release. Discovery, local API pairing, lamp configuration and actual native synchronization must be tested separately. Version 1.12 uses the legacy local Bridge API over HTTP for setup; the new selection control does not change that transport or the protocol used by the native Philips service.
