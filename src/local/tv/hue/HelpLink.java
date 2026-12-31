package local.tv.hue;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

/** Fixed public resources only. No device, pairing or network data goes into a QR. */
enum HelpLink {
 GUIDE("https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/blob/v1.15.1-test56/docs/INSTALL.md#enter-a-tv-pin-from-a-computer"),
 TOOLS("https://github.com/johnfromul/Philips-Ambilight-HUE-Android-TV-Google-TV/archive/refs/tags/v1.15.1-test56.zip"),
 PHILIPS("https://tv-sound-monitors.philips.com/s/article/How-to-setup-Ambilight-with-Philips-Wireless-Speakers-on-the-Philips-Android-TV-1704804539511?language=en_US");
 final String url;
 HelpLink(String url){this.url=url;}

 BitMatrix code(int pixels) throws WriterException {
  return new QRCodeWriter().encode(url,BarcodeFormat.QR_CODE,pixels,pixels);
 }
}
