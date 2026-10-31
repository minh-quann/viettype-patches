import com.android.apksig.*;
import java.io.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;

/** Signs only local test artifacts; does not read the user's Morphe signing key. */
public class SignApk {
    public static void main(String[] args) throws Exception {
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = new FileInputStream(args[0])) { store.load(in, "android".toCharArray()); }
        PrivateKey key = (PrivateKey) store.getKey("local-test", "android".toCharArray());
        List<X509Certificate> certs = Collections.singletonList((X509Certificate) store.getCertificate("local-test"));
        ApkSigner.SignerConfig signer = new ApkSigner.SignerConfig.Builder("local-test", key, certs).build();
        new ApkSigner.Builder(Collections.singletonList(signer)).setInputApk(new File(args[1]))
            .setOutputApk(new File(args[2])).setV1SigningEnabled(true).setV2SigningEnabled(true)
            .setV3SigningEnabled(true).setMinSdkVersion(26).build().sign();
        ApkVerifier.Result result = new ApkVerifier.Builder(new File(args[2])).build().verify();
        if (!result.isVerified()) throw new IllegalStateException("APK signature verification failed: " + result.getErrors());
        System.out.println("Verified local test APK signature: " + args[2]);
    }
}
