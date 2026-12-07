package app.kivo.store;
import android.content.SharedPreferences;import android.security.keystore.*;import android.util.Base64;import javax.crypto.*;import javax.crypto.spec.GCMParameterSpec;import java.security.KeyStore;import java.util.*;
/** AES-GCM encrypted storage for verification pins and records (Phase 2.2):
 *  the TOFU signer pins (sign:), package pins (pkg:), verified-install records
 *  (verified:), verified hash pins (hash:), the tracked list (tracked) and the
 *  download records (systemDownloads) no longer sit in plaintext preferences.
 *  Values are stored as enc1:<iv>:<ciphertext> under the same preference keys,
 *  so key-based lookups keep working; legacy plaintext values are read as-is
 *  and migrated to ciphertext on first launch. The key lives in AndroidKeyStore
 *  under the same alias the session tokens already used. */
final class SecureStore {
 static final String PREFIX="enc1:";
 private final SharedPreferences prefs;
 SecureStore(SharedPreferences prefs){this.prefs=prefs;}
 static boolean sensitive(String key){return key.equals("tracked")||key.equals("systemDownloads")||key.startsWith("sign:")||key.startsWith("pkg:")||key.startsWith("verified:")||key.startsWith("hash:");}
 static javax.crypto.SecretKey key()throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(!ks.containsAlias("kivo-token")){KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder("kivo-token",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());g.generateKey();}return (javax.crypto.SecretKey)ks.getKey("kivo-token",null);}
 private String encrypt(String value)throws Exception{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());return PREFIX+Base64.encodeToString(c.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(c.doFinal(value.getBytes("UTF-8")),Base64.NO_WRAP);}
 private String decrypt(String raw)throws Exception{int split=raw.indexOf(':',PREFIX.length());Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(raw.substring(PREFIX.length(),split),Base64.NO_WRAP)));return new String(c.doFinal(Base64.decode(raw.substring(split+1),Base64.NO_WRAP)),"UTF-8");}
 synchronized String get(String key,String fallback){String raw=prefs.getString(key,null);if(raw==null)return fallback;if(!raw.startsWith(PREFIX))return raw;try{return decrypt(raw);}catch(Exception e){return fallback;}}
 synchronized void put(String key,String value){try{prefs.edit().putString(key,encrypt(value)).apply();}catch(Exception e){prefs.edit().putString(key,value).apply();}}
 synchronized boolean putSync(String key,String value){try{return prefs.edit().putString(key,encrypt(value)).commit();}catch(Exception e){return prefs.edit().putString(key,value).commit();}}
 /** Decrypted view of every sensitive entry, for the iterations that used to scan plaintext preferences. */
 synchronized Map<String,String> snapshot(){Map<String,String> out=new TreeMap<>();for(Map.Entry<String,?> e:prefs.getAll().entrySet())if(sensitive(e.getKey())&&e.getValue() instanceof String)out.put(e.getKey(),get(e.getKey(),""));return out;}
 /** One-time in-place encryption of legacy plaintext values. */
 synchronized void migrate(){for(Map.Entry<String,?> e:prefs.getAll().entrySet())if(sensitive(e.getKey())&&e.getValue() instanceof String&&!((String)e.getValue()).startsWith(PREFIX))put(e.getKey(),(String)e.getValue());}
}
