package app.kivo.store;

import java.util.*;

public final class CatalogIdentityTest {
    static CatalogIdentity.Record record(String pkg, String id, String source, long version,
                                         String signer, int min, Set<String> abis, long updated) {
        return new CatalogIdentity.Record(pkg, id, source, version, signer, min, 0, abis, updated);
    }
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        String a = repeat('a'), b = repeat('b');
        CatalogIdentity.Record gh = record("org.example.reader", "github:owner/repo", "github", 12, a, 26,
                Collections.singleton("arm64-v8a"), 10);
        CatalogIdentity.Record fd = record("org.example.reader", "fdroid:org.example.reader", "fdroid", 11, a, 26,
                Collections.<String>emptySet(), 20);
        CatalogIdentity.Record other = record("org.example.other", "github:owner/other", "github", 99, b, 26,
                Collections.<String>emptySet(), 30);
        CatalogIdentity.Record conflict = record("org.example.reader", "izzy:org.example.reader", "izzy", 13, b, 26,
                Collections.<String>emptySet(), 40);
        CatalogIdentity.Record invalid = record("Not a package", "github:bad", "github", 1, a, 1,
                Collections.<String>emptySet(), 1);

        Map<String, CatalogIdentity.Group> groups = CatalogIdentity.group(Arrays.asList(gh, fd, other, conflict, invalid));
        check(groups.size() == 2, "Only valid package names are grouped");
        CatalogIdentity.Group reader = groups.get("org.example.reader");
        check(reader.sources().size() == 3, "All source alternatives remain available");
        check(reader.hasSignerConflict(), "Different signing certificates are exposed as a conflict");
        check(reader.bestCompatible(35, Collections.singleton("arm64-v8a"), a) == gh,
                "Installed signer and device ABI constrain recommendation");
        check(reader.bestCompatible(35, Collections.singleton("arm64-v8a"), b) == conflict,
                "Alternative signer can be selected only when it matches installed signer");
        check(reader.bestCompatible(35, Collections.singleton("x86_64"), a) == fd,
                "Universal F-Droid APK is fallback when ABI-specific candidate is incompatible");
        check(reader.bestCompatible(25, Collections.singleton("arm64-v8a"), "") == null,
                "Minimum SDK is enforced");
        check(CatalogIdentity.group(Collections.singletonList(gh)).get("org.example.reader").sources().size() == 1,
                "Single source remains a valid group");
        System.out.println("PASS CatalogIdentityTest");
    }
    static String repeat(char c) { char[] v = new char[64]; Arrays.fill(v, c); return new String(v); }
}
