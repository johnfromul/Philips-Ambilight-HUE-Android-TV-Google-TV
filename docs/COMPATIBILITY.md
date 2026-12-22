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
| OLED806 | TPM211EA_R101.001.005.115 | [Manuel][806] confirmed Direct Sync with Bridge Pro using [JointSpace Automatic][806-settings]. His V2 ran separately through Home Assistant. |
| 65OLED809 | TPM231WW, exact build not reported | [Tomasz][809] confirmed native mode with 10 lights on a standard white Hue Bridge. He did not specify the exact Bridge model. |

### OLED810 with Hue lights

A [48OLED810/12 owner](https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/issues/2) reported working Direct Sync via Air with five Hue lights on a Bridge V2 using 1.15, with two unexpected stops. The [test51 release notes](RELEASE-1.15.1-test51.md) describe the checks based on those reports. Confirmation on the affected TV is pending.

## OLED810 and TAW6205 speaker LEDs

**🟠 Open issue · Under investigation.** [Thomas][thomas] and [Steini][steini] reported problems getting two Philips TAW6205 speakers to follow Ambilight on the OLED810. Steini saw speakers 1 and 2 during discovery. Both owners saw “LED 2” twice in the Philips Wireless Home Speakers configuration. Steini reported no LED synchronisation in either app mode.

The TV controls the speaker LEDs. Direct Sync can use Ambilight Air as a colour source for Hue lights. We have yet to establish whether the two menu entries control different speakers or whether the app affects the behaviour. Neither owner confirmed Hue light sync on this model.

If you have this setup, please check which speaker responds to each LED entry with both sync modes stopped and the app closed. Include the TV and speaker firmware versions and whether you previously paired “Ambilight Air TV” in your [forum reply][thomas].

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
