package app.kivo.store;

import java.util.*;

/**
 * Stable identity and safe grouping rules for the unified Kivo catalog.
 * Records are grouped only by a syntactically valid Android package name.
 * Source identity is retained so alternate publishers are never overwritten.
 */
final class CatalogIdentity {
    private CatalogIdentity() {}

    static final class Record {
        final String packageName, sourceId, source, signer;
        final long versionCode, updatedAt;
        final int minSdk, maxSdk;
        final Set<String> abis;

        Record(String packageName, String sourceId, String source, long versionCode,
               String signer, int minSdk, int maxSdk, Set<String> abis, long updatedAt) {
            this.packageName = clean(packageName);
            this.sourceId = clean(sourceId);
            this.source = clean(source);
            this.versionCode = versionCode;
            this.signer = normalizeSigner(signer);
            this.minSdk = Math.max(1, minSdk);
            this.maxSdk = maxSdk <= 0 ? Integer.MAX_VALUE : maxSdk;
            this.abis = Collections.unmodifiableSet(new HashSet<>(abis == null
                    ? Collections.<String>emptySet() : abis));
            this.updatedAt = Math.max(0, updatedAt);
        }

        boolean valid() {
            return validPackage(packageName) && !sourceId.isEmpty() && !source.isEmpty()
                    && versionCode >= 0 && minSdk <= maxSdk;
        }

        boolean compatible(int sdk, Set<String> deviceAbis) {
            if (!valid() || sdk < minSdk || sdk > maxSdk) return false;
            return abis.isEmpty() || deviceAbis != null && !Collections.disjoint(abis, deviceAbis);
        }
    }

    static final class Group {
        final String packageName;
        private final Map<String, Record> sources = new LinkedHashMap<>();

        Group(String packageName) { this.packageName = packageName; }

        void add(Record record) {
            if (record == null || !record.valid() || !packageName.equals(record.packageName)) return;
            Record old = sources.get(record.sourceId);
            if (old == null || compareFreshness(record, old) > 0) sources.put(record.sourceId, record);
        }

        List<Record> sources() {
            List<Record> result = new ArrayList<>(sources.values());
            Collections.sort(result, (a, b) -> {
                int version = Long.compare(b.versionCode, a.versionCode);
                if (version != 0) return version;
                int trust = Boolean.compare(isVerified(b), isVerified(a));
                if (trust != 0) return trust;
                int freshness = Long.compare(b.updatedAt, a.updatedAt);
                return freshness != 0 ? freshness : a.sourceId.compareTo(b.sourceId);
            });
            return Collections.unmodifiableList(result);
        }

        boolean hasSignerConflict() {
            Set<String> signers = new HashSet<>();
            for (Record r : sources.values()) if (!r.signer.isEmpty()) signers.add(r.signer);
            return signers.size() > 1;
        }

        Record bestCompatible(int sdk, Set<String> abis, String installedSigner) {
            String pin = normalizeSigner(installedSigner);
            for (Record r : sources()) {
                if (!r.compatible(sdk, abis)) continue;
                // If an installed signer is known, never recommend an alternate signer.
                if (!pin.isEmpty() && !pin.equals(r.signer)) continue;
                return r;
            }
            return null;
        }
    }

    static Map<String, Group> group(Collection<Record> records) {
        Map<String, Group> result = new TreeMap<>();
        if (records == null) return result;
        for (Record record : records) {
            if (record == null || !record.valid()) continue;
            Group group = result.get(record.packageName);
            if (group == null) {
                group = new Group(record.packageName);
                result.put(record.packageName, group);
            }
            group.add(record);
        }
        return Collections.unmodifiableMap(result);
    }

    static boolean validPackage(String value) {
        return value != null && value.matches("[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+");
    }

    private static int compareFreshness(Record a, Record b) {
        int version = Long.compare(a.versionCode, b.versionCode);
        if (version != 0) return version;
        int trust = Boolean.compare(isVerified(a), isVerified(b));
        return trust != 0 ? trust : Long.compare(a.updatedAt, b.updatedAt);
    }

    private static boolean isVerified(Record record) {
        return "fdroid".equals(record.source) || "izzy".equals(record.source);
    }

    private static String normalizeSigner(String signer) {
        String value = clean(signer).toLowerCase(Locale.ROOT);
        return value.matches("[a-f0-9]{64}") ? value : "";
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
}
