package app.kivo.store;
import java.util.*;
/** Security sentinel (Phase 2.6): decides whether an app installed from a signed
 *  index needs a warning because it disappeared from that index or its signer
 *  changed there. Pure and JVM-testable; detection reuses the same signer strings
 *  the install pipeline already compares (sorted, comma-joined SHA-256 hashes). */
public final class Sentinel {
 private Sentinel(){}
 public enum Alert{NONE,REMOVED_FROM_INDEX,SIGNER_CHANGED}
 /** wasInIndex/nowInIndex refer to the signed index the app came from.
  *  installedSigner and indexSigner are the joined signer strings ("" if unknown). */
 public static Alert evaluate(boolean wasInIndex,boolean nowInIndex,String installedSigner,String indexSigner){
  if(!wasInIndex)return Alert.NONE;
  if(!nowInIndex)return Alert.REMOVED_FROM_INDEX;
  if(installedSigner!=null&&!installedSigner.isEmpty()&&indexSigner!=null&&!indexSigner.isEmpty()&&!installedSigner.equals(indexSigner))return Alert.SIGNER_CHANGED;
  return Alert.NONE;
 }
 public static String message(Alert alert,String appName){
  switch(alert){
   case REMOVED_FROM_INDEX:return "«"+appName+"» ya no aparece en el catálogo verificado del que la instalaste. No la actualices desde ningún sitio y valora desinstalarla: quien la publicaba la retiró o perdió el control de la cuenta.";
   case SIGNER_CHANGED:return "La firma de «"+appName+"» cambió en el catálogo verificado. Una app legítima no cambia de firma al actualizar: no instales la nueva versión y valora desinstalar la actual.";
   default:return "";
  }
 }
 /** Joins a signer list the same way the install pipeline does (sorted, comma-joined). */
 public static String joinSigners(List<String> signers){if(signers==null||signers.isEmpty())return "";List<String> sorted=new ArrayList<>(signers);Collections.sort(sorted);return String.join(",",sorted);}
}
