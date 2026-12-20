# Compatibility

Compatibility depends on the Philips Android TV or Google TV firmware and the selected sync mode. Titan OS is unsupported.

## Direct Sync in 1.15

Direct Sync has been tested on the OLED808 and OLED909 (TPM231WW) and the 55POS901F/12 (QM161E). On the POS901F running QM161E.0.26.70.1, test40 used JointSpace measured in Automatic mode and stopped Direct Sync when the original Philips Ambilight + Hue was enabled. These results apply to the tested configurations.

## Native mode in 1.15

During development on OLED808 and OLED909 with TPM231WW firmware ending in .214, the original Philips service could stall during V2 discovery with another Bridge online. See the [two-Bridge instructions](RELEASE-1.15.md). Test50 on the OLED909 verified a V2 restart after a rejected Pro selection with the Hue module disabled. Older TVs such as the POS901F use their original Philips setup for native operation.

Use Direct Sync with HTTPS for Bridge Pro on a stock TV. Native Pro requires confirmation from a compatible module on a rooted TV. Standby and Ambilight Air behaviour depend on TV firmware and power settings.

## Earlier Philips native integration · 1.12

The original setup uses the Philips Hue provider, LinkService, native HueService and TV API on compatible TPM231WW TVs.

| TV | Firmware | Evidence |
| --- | --- | --- |
| Philips 65OLED909 | TPM231WW_R.201.100.146.220, build 3000428 | Owner’s TV; rootless clean setup, local TV pairing, two-lamp red/blue sync |
| Philips OLED808 | TPM231WW_R.201.100.228.212 | Alex’s report: fixed multilingual PIN capture works; Bridge pairing, lamp setup and synchronization work |

OLED808 and OLED909 are verified configurations, not a claim covering every firmware revision. Other TPM231WW Android TV / Google TV models are candidates requiring testing. No blanket exclusion or inclusion is made by model year.

Alex also confirmed on his OLED808 that the original lamp state returns when the TV is switched off and synchronization resumes when it is switched on. These observations depend on his saved native settings and firmware; they are not guaranteed for every model or every standby/power-loss scenario.

Hue Bridge V2 is verified. Hue Bridge Pro remains unverified. Discovery, local API pairing, lamp configuration and actual native synchronization must be tested separately. Version 1.12 uses the legacy local Bridge API over HTTP for setup; the new selection control does not change that transport or the protocol used by the native Philips service.
