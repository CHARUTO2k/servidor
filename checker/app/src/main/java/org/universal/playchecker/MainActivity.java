package org.universal.playchecker;
import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.*;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.widget.*;
import android.view.View;
import android.view.WindowInsets;
import java.util.Locale;
public class MainActivity extends Activity {
 LinearLayout root; int tab=0, section=0; ScrollView scroll; StringBuilder report; int green=0xff72e2a5, amber=0xffffcf70, red=0xffff9999, white=0xfff5efff;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
 TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(4),0,dp(4));return t;}
 void card(String title,String body,int color){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(12),dp(16),dp(12));GradientDrawable bg=new GradientDrawable();bg.setColor(0xff241b38);bg.setStroke(dp(1),0xff493761);bg.setCornerRadius(dp(20));box.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);if(tab==0||tab==section)root.addView(box,lp);TextView h=label(title,18,color);h.setTypeface(null,Typeface.BOLD);box.addView(h);box.addView(label(body,15,white));report.append(title).append("\n").append(body).append("\n\n");}
 void button(String title,Runnable action){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextColor(white);GradientDrawable bg=new GradientDrawable();bg.setColor(0xff674ba3);bg.setCornerRadius(dp(16));b.setBackground(bg);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(48));bp.bottomMargin=dp(8);b.setLayoutParams(bp);b.setOnClickListener(v->action.run());root.addView(b);}
 void service(String title,String pkg){try{PackageInfo p=getPackageManager().getPackageInfo(pkg,0);boolean enabled=p.applicationInfo!=null&&p.applicationInfo.enabled;card(title,(enabled?"Ativo":"Desativado")+"\nVersão: "+p.versionName,enabled?green:amber);}catch(PackageManager.NameNotFoundException e){card(title,"Não encontrado",red);}catch(Exception e){card(title,"Não foi possível consultar",amber);}}
 private void openCheckerUpdates(){
     android.net.Uri page=android.net.Uri.parse(
             "https://github.com/CHARUTO2k/servidor/actions/workflows/checker-apk.yml");
     try {
         startActivity(new Intent(Intent.ACTION_VIEW,page));
     } catch(android.content.ActivityNotFoundException e) {
         Toast.makeText(this,"Nenhum navegador disponível.",Toast.LENGTH_LONG).show();
     }
 }
 private boolean advancedDiagnosisRunning;

 private void offerAdvancedDiagnosis(){
     if(advancedDiagnosisRunning)return;
     new android.app.AlertDialog.Builder(this)
             .setTitle("Diagnóstico avançado com root")
             .setMessage("O gerenciador de root pode pedir autorização. O teste consulta o estado do SELinux, duas proteções do kernel e as permissões da pasta /data/adb.")
             .setPositiveButton("Solicitar acesso",(dialog,which)->runAdvancedDiagnosis())
             .setNegativeButton("Continuar no modo básico",null)
             .show();
 }

 private void runAdvancedDiagnosis(){
     if(advancedDiagnosisRunning)return;
     advancedDiagnosisRunning=true;
     new Thread(()->{
         String result=readAdvancedDiagnosis();
         runOnUiThread(()->{
             advancedDiagnosisRunning=false;
             if(isFinishing()||isDestroyed())return;
             new android.app.AlertDialog.Builder(this)
                     .setTitle("Diagnóstico avançado")
                     .setMessage(result)
                     .setPositiveButton("Fechar",null)
                     .show();
         });
     }).start();
 }

 private static String readAdvancedDiagnosis(){
     Process process=null;
     try {
         String command="[ \"$(id -u)\" = 0 ] || exit 42; "
                 +"printf 'CHECKER_ROOT\\n'; "
                 +"printf 'SELinux=%s\\n' \"$(getenforce 2>/dev/null)\"; "
                 +"printf 'Log do kernel=%s\\n' \"$(cat /proc/sys/kernel/dmesg_restrict 2>/dev/null)\"; "
                 +"printf 'Endereços do kernel=%s\\n' \"$(cat /proc/sys/kernel/kptr_restrict 2>/dev/null)\"; "
                 +"if [ -d /data/adb ]; then "
                 +"printf 'Pasta /data/adb=%s\\n' \"$(stat -c %a /data/adb 2>/dev/null || printf indisponivel)\"; "
                 +"else printf 'Pasta /data/adb=ausente ou inacessivel\\n'; fi";
         process=new ProcessBuilder("su","-c",command).redirectErrorStream(true).start();
         long deadline=android.os.SystemClock.elapsedRealtime()+30000;
         while(true){
             try {
                 int status=process.exitValue();
                 if(status==42)return "O comando su abriu, mas o perfil não forneceu UID 0.";
                 if(status!=0)return "O comando su encerrou com código "+status
                         +". Confira a autorização do Checker no gerenciador de root.";
                 break;
             } catch(IllegalThreadStateException running) {
                 if(android.os.SystemClock.elapsedRealtime()>=deadline){
                     return "Tempo de autorização esgotado. O modo básico segue disponível.";
                 }
                 Thread.sleep(100);
             }
         }
         byte[] buffer=new byte[2048];
         java.io.InputStream output=process.getInputStream();
         int count=output.read(buffer);
         String raw=count<0?"":new String(buffer,0,count,java.nio.charset.StandardCharsets.UTF_8);
         if(!java.util.Arrays.asList(raw.split("\\r?\\n")).contains("CHECKER_ROOT"))return "Acesso root não confirmado. O modo básico segue disponível.";
         StringBuilder result=new StringBuilder("Acesso root confirmado.");
         for(String line:raw.split("\\r?\\n")){
             if(line.matches("SELinux=(Enforcing|Permissive|Disabled)")
                     ||line.matches("(Log do kernel|Endereços do kernel)=[012]")
                     ||line.matches("Pasta /data/adb=([0-7]{3,4}|indisponivel|ausente ou inacessivel)")){
                 result.append("\n").append(line.replace("=",": "));
             }
         }
         return result.toString();
     } catch(InterruptedException e) {
         Thread.currentThread().interrupt();
         return "Diagnóstico interrompido.";
     } catch(java.io.IOException|SecurityException e) {
         return process==null?"O Checker não conseguiu iniciar o comando su neste ambiente."
                 :"O comando su iniciou, mas a leitura do resultado falhou.";
     } finally {
         if(process!=null)process.destroy();
     }
 }

 private void showDiagnosticMenu(){
     String[] actions={
             "Consultar certificação Play Protect",
             "Consultar API Play Integrity",
             "Executar atestação local",
             "Ler estrutura de XML",
             "Atualizar lista de revogação",
             "Diagnóstico avançado com root"
     };
     Runnable[] handlers={
             this::showCertificationGuide,
             this::officialRequest,
             this::attest,
             this::pickAttestationXml,
             this::updateStatus,
             this::offerAdvancedDiagnosis
     };
     new android.app.AlertDialog.Builder(this)
             .setTitle("Ferramentas de diagnóstico")
             .setItems(actions,(dialog,which)->handlers[which].run())
             .setNegativeButton("Fechar",null)
             .show();
 }
 private void showCertificationGuide(){
     new android.app.AlertDialog.Builder(this)
             .setTitle("Consultar certificação Play Protect")
             .setMessage("Na Play Store, toque na foto do perfil e abra Configurações > Sobre > Certificação do Play Protect.\n\nConfira a mensagem exibida e registre o resultado ao voltar ao Checker.")
             .setPositiveButton("Abrir Play Store",(dialog,which)->openStore())
             .setNeutralButton("Ajuda do Google",(dialog,which)->{
                 try {
                     startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(
                             "https://support.google.com/android/answer/7165974?hl=pt-BR")));
                 } catch(android.content.ActivityNotFoundException e) {
                     Toast.makeText(this,"Nenhum navegador disponível.",Toast.LENGTH_LONG).show();
                 }
             })
             .setNegativeButton("Voltar",null)
             .show();
 }
 void openStore(){try{Intent i=getPackageManager().getLaunchIntentForPackage("com.android.vending");if(i!=null){startActivity(i);return;}}catch(Exception ignored){}Toast.makeText(this,"Play Store indisponível",Toast.LENGTH_LONG).show();}
 long memoryMb(){android.app.ActivityManager.MemoryInfo mi=new android.app.ActivityManager.MemoryInfo();((android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);return mi.totalMem/1048576L;}
 String integrityReport(){return getPreferences(0).getString("integrity","BASIC: não informado\nDEVICE: não informado\nSTRONG: não informado")+"\n"+getPreferences(0).getString("integrity_date","")+"\nRegistro informado pelo usuário, não autenticado pelo aplicativo. Não garante acesso a bancos ou jogos.";}
 void recordIntegrity(){
     recordIntegrity(new boolean[3], "Marque os níveis retornados pelo Google");
 }
 void recordIntegrity(boolean[] checked, String title){
     String[] levels={"BASIC","DEVICE","STRONG"};
     new android.app.AlertDialog.Builder(this).setTitle(title).setMultiChoiceItems(levels,checked,(dialog,which,on)->checked[which]=on).setPositiveButton("Registrar teste concluído",(dialog,which)->{StringBuilder s=new StringBuilder();for(int j=0;j<3;j++)s.append(levels[j]).append(checked[j]?": retornado":": não retornado").append("\n");getPreferences(0).edit().putString("integrity",s.toString()).putString("integrity_date",java.text.DateFormat.getDateTimeInstance().format(new java.util.Date())).apply();refresh();}).setNegativeButton("Cancelar / teste indisponível",null).show();}
 boolean active(String pkg){try{return getPackageManager().getApplicationInfo(pkg,0).enabled;}catch(Exception e){return false;}}
 void saveSnapshot(){String entry=java.text.DateFormat.getDateTimeInstance().format(new java.util.Date())+" • "+Build.MODEL+" • Android "+Build.VERSION.RELEASE+"\nCertificação (manual): "+getPreferences(0).getString("cert","Não informado")+"\n"+integrityReport()+"\nPlay Store ativa: "+active("com.android.vending")+"; Serviços Google ativos: "+active("com.google.android.gms")+"\n"+securitySummary()+"\n"+getPreferences(0).getString("attestation","Sem atestação");org.json.JSONArray a;try{a=new org.json.JSONArray(getPreferences(0).getString("history","[]"));}catch(Exception e){a=new org.json.JSONArray();}org.json.JSONArray next=new org.json.JSONArray();next.put(entry);for(int j=0;j<Math.min(19,a.length());j++)next.put(a.optString(j));getPreferences(0).edit().putString("history",next.toString()).apply();refresh();}
 String compareHistory(){try{org.json.JSONArray h=new org.json.JSONArray(getPreferences(0).getString("history","[]"));if(h.length()<2)return "Salve dois diagnósticos para comparar.";String newer=h.getString(0),older=h.getString(1);StringBuilder s=new StringBuilder("Comparação dos dois últimos registros locais. Não é uma nova consulta ao Google.\n");String[] keys={"Certificação (manual):","Play Store ativa:","PKIX local:","Verified Boot declarado:","Patch Android (atestado localmente):","Patch fornecedor (atestado localmente):","Patch boot (atestado localmente):","Lista de revogação:"};for(String key:keys){String before=historyField(older,key),after=historyField(newer,key);s.append("\n").append(key).append(" ").append(before.equals(after)?"Sem alteração registrada: "+after:before+" → "+after).append("\n");}return s.toString();}catch(Exception e){return "Comparação indisponível.";}}
 String historyField(String entry,String key){for(String line:entry.split("\\n"))if(line.startsWith(key))return line.substring(key.length()).trim();return "Não registrado";}
 String history(){try{org.json.JSONArray a=new org.json.JSONArray(getPreferences(0).getString("history","[]"));StringBuilder s=new StringBuilder();for(int j=0;j<a.length();j++)s.append(a.optString(j)).append("\n────────\n");return a.length()==0?"Nenhum teste salvo.":s.toString();}catch(Exception e){return "Histórico indisponível.";}}
 String compatibilityReport(){String cert=getPreferences(0).getString("cert","Não informado");String i=getPreferences(0).getString("integrity","");StringBuilder s=new StringBuilder();s.append("Serviços Google: ").append(active("com.android.vending")&&active("com.google.android.gms")?"Presentes e ativos":"Verificar instalação e ativação").append("\nCertificação (registro manual): ").append(cert).append("\n");s.append("Integridade: ").append(i.isEmpty()?"Sem registro; execute o teste oficial.":i).append("\n");android.os.StatFs fs=new android.os.StatFs(getFilesDir().getAbsolutePath());s.append("Espaço livre: ").append(fs.getAvailableBytes()/1073741824L).append(" GiB\n");s.append("NFC declarado: ").append(getPackageManager().hasSystemFeature("android.hardware.nfc")?"Sim":"Não").append("\n");s.append("Vulkan declarado: ").append(getPackageManager().hasSystemFeature("android.hardware.vulkan.version")?"Sim":"Não").append("\n");s.append("Android API: ").append(Build.VERSION.SDK_INT).append("\nABIs: ").append(android.text.TextUtils.join(", ",Build.SUPPORTED_ABIS)).append("\n\n");if(cert.equals("Não certificado"))s.append("Prioridade: resolver a certificação pelos canais oficiais.\n");if(i.contains("DEVICE: não retornado"))s.append("DEVICE ausente no registro manual: alguns aplicativos podem recusar acesso.\n");return s.append("Jogos: confira API mínima, ABI, GPU e armazenamento exigidos pelo título.\nBancos: confira os requisitos de segurança e suporte do banco. NFC não garante pagamentos.\nNenhum aplicativo específico foi testado; não há previsão de aprovação.").toString();}
 String advice(){String cert=getPreferences(0).getString("cert","Não informado"),i=getPreferences(0).getString("integrity","");StringBuilder s=new StringBuilder();if(!active("com.android.vending")||!active("com.google.android.gms"))s.append("Confira a instalação e ativação dos serviços Google por canais oficiais.\n");if(cert.equals("Não certificado"))s.append("Consulte o suporte da ROM e as opções oficiais de restauração do sistema. O aplicativo não concede certificação.\n");else if(cert.equals("Certificado"))s.append("Certificação registrada como positiva pelo usuário; não implica aprovação em todos os níveis de integridade.\n");else s.append("Consulte a certificação na Play Store e registre o resultado.\n");if(i.isEmpty())s.append("Execute o teste oficial de integridade antes de concluir sobre bancos ou jogos.");else if(i.contains("DEVICE: não retornado"))s.append("DEVICE não retornado no registro manual: consulte os requisitos oficiais do Google e do aplicativo afetado.");else s.append("Compare os níveis registrados com os requisitos do aplicativo afetado. Não há garantia de compatibilidade.");return s.toString();}
 boolean probing=false;
 void securityProbe(){if(probing)return;probing=true;new Thread(()->{String result;String alias="checker_probe_"+java.util.UUID.randomUUID();try{java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore");ks.load(null);try{java.security.KeyPairGenerator g=java.security.KeyPairGenerator.getInstance("EC","AndroidKeyStore");g.initialize(new android.security.keystore.KeyGenParameterSpec.Builder(alias,android.security.keystore.KeyProperties.PURPOSE_SIGN|android.security.keystore.KeyProperties.PURPOSE_VERIFY).setDigests(android.security.keystore.KeyProperties.DIGEST_SHA256).build());java.security.KeyPair pair=g.generateKeyPair();java.security.Signature sig=java.security.Signature.getInstance("SHA256withECDSA");byte[] data=new byte[32];new java.security.SecureRandom().nextBytes(data);sig.initSign(pair.getPrivate());sig.update(data);byte[] signed=sig.sign();sig.initVerify(pair.getPublic());sig.update(data);boolean ok=sig.verify(signed);android.security.keystore.KeyInfo info=java.security.KeyFactory.getInstance(pair.getPrivate().getAlgorithm(),"AndroidKeyStore").getKeySpec(pair.getPrivate(),android.security.keystore.KeyInfo.class);result="Assinatura local: "+(ok?"validada":"falhou")+"\nChave em hardware seguro (informação local): "+info.isInsideSecureHardware();}finally{ks.deleteEntry(alias);}}catch(Exception e){result="Teste indisponível: "+e.getClass().getSimpleName();}final String value=result;runOnUiThread(()->{probing=false;getPreferences(0).edit().putString("keyprobe",value).apply();refresh();});}).start();}
 boolean attesting=false;
 String certificateDetails(java.security.cert.Certificate[] chain){StringBuilder s=new StringBuilder();try{java.security.cert.X509Certificate last=(java.security.cert.X509Certificate)chain[chain.length-1];byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(last.getEncoded());StringBuilder hex=new StringBuilder();for(byte b:digest)hex.append(String.format(java.util.Locale.ROOT,"%02X",b&255));s.append("SHA-256 do último certificado: ").append(hex).append("\n");s.append("Certificado final autoassinado: ");try{last.verify(last.getPublicKey());s.append(last.getSubjectX500Principal().equals(last.getIssuerX500Principal())?"Sim":"Não confirmado");}catch(Exception e){s.append("Não confirmado");}s.append("\nAutoassinatura não estabelece confiança. Raízes oficiais e revogação ainda não verificadas.");}catch(Exception e){return "Detalhes da cadeia indisponíveis.";}return s.toString();}
 String referenceCheck(java.security.cert.Certificate[] chain){try{java.io.InputStream input=getAssets().open("attestation-roots.json");java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();try{byte[] buf=new byte[4096];int n;while((n=input.read(buf))!=-1){if(out.size()+n>65536)throw new java.io.IOException();out.write(buf,0,n);}}finally{input.close();}org.json.JSONArray roots=new org.json.JSONArray(out.toString("UTF-8"));java.security.cert.CertificateFactory cf=java.security.cert.CertificateFactory.getInstance("X.509");java.security.cert.X509Certificate last=(java.security.cert.X509Certificate)chain[chain.length-1];boolean match=false;for(int i=0;i<roots.length();i++){java.security.cert.X509Certificate reference=(java.security.cert.X509Certificate)cf.generateCertificate(new java.io.ByteArrayInputStream(roots.getString(i).getBytes("US-ASCII")));if(last.getPublicKey().equals(reference.getPublicKey()))match=true;}return "Comparação local da chave pública final com raízes oficiais do Google (snapshot da compilação): "+(match?"Coincidente":"Não coincidente")+"\nNão equivale a validação PKIX completa, revogação ou autenticação externa.";}catch(Exception e){return "Referências oficiais indisponíveis: "+e.getClass().getSimpleName();}}
 String assetText(String name,int limit)throws Exception{try(java.io.InputStream in=getAssets().open(name);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>limit)throw new java.io.IOException("Limite");out.write(b,0,n);}return out.toString("UTF-8");}}
 boolean updatingStatus=false;
 org.json.JSONObject statusSnapshot()throws Exception{java.io.File file=new java.io.File(getFilesDir(),"status-cache.json");if(file.exists()){try(java.io.InputStream in=new android.util.AtomicFile(file).openRead();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>8388608)throw new java.io.IOException("Limite");out.write(b,0,n);}return new org.json.JSONObject(out.toString("UTF-8"));}catch(Exception ignored){}}return new org.json.JSONObject().put("entries",new org.json.JSONObject(assetText("attestation-status.json",8388608)).getJSONObject("entries")).put("downloaded",assetText("attestation-snapshot.txt",256).trim());}
 void updateStatus(){if(updatingStatus||attesting)return;new android.app.AlertDialog.Builder(this).setTitle("Atualizar lista oficial").setMessage("Conectar ao Google por HTTPS para baixar a lista pública? Nenhum certificado ou relatório será enviado. O Google poderá receber dados normais da conexão, como IP.").setNegativeButton("Cancelar",null).setPositiveButton("Atualizar",(d,w)->{if(updatingStatus||attesting)return;updatingStatus=true;refresh();new Thread(()->{String msg;javax.net.ssl.HttpsURLConnection conn=null;try{conn=(javax.net.ssl.HttpsURLConnection)new java.net.URL("https://android.googleapis.com/attestation/status").openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(15000);conn.setReadTimeout(15000);if(conn.getResponseCode()!=200)throw new java.io.IOException("HTTP "+conn.getResponseCode());java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=conn.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>8388608)throw new java.io.IOException("Limite");out.write(b,0,n);}}org.json.JSONObject entries=new org.json.JSONObject(out.toString("UTF-8")).getJSONObject("entries");if(entries.length()==0)throw new java.io.IOException("Lista vazia");String date=new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z",java.util.Locale.ROOT).format(new java.util.Date());byte[] data=new org.json.JSONObject().put("entries",entries).put("downloaded",date).toString().getBytes("UTF-8");android.util.AtomicFile file=new android.util.AtomicFile(new java.io.File(getFilesDir(),"status-cache.json"));java.io.FileOutputStream stream=file.startWrite();try{stream.write(data);file.finishWrite(stream);}catch(Exception e){file.failWrite(stream);throw e;}msg="Lista atualizada. Execute nova atestação.";}catch(Exception e){msg="Atualização falhou; cópia anterior preservada.";}finally{if(conn!=null)conn.disconnect();}final String result=msg;runOnUiThread(()->{updatingStatus=false;getPreferences(0).edit().putString("status_update_result",result).apply();refresh();Toast.makeText(this,result,Toast.LENGTH_LONG).show();});}).start();}).show();}
 String trustDiagnostics(java.security.cert.Certificate[] chain){StringBuilder s=new StringBuilder();try{org.json.JSONArray roots=new org.json.JSONArray(assetText("attestation-roots.json",65536));java.security.cert.CertificateFactory cf=java.security.cert.CertificateFactory.getInstance("X.509");java.util.Set<java.security.cert.TrustAnchor> anchors=new java.util.HashSet<>();java.util.List<java.security.cert.Certificate> path=new java.util.ArrayList<>(java.util.Arrays.asList(chain));for(int i=0;i<roots.length();i++){java.security.cert.X509Certificate root=(java.security.cert.X509Certificate)cf.generateCertificate(new java.io.ByteArrayInputStream(roots.getString(i).getBytes("US-ASCII")));anchors.add(new java.security.cert.TrustAnchor(root,null));if(!path.isEmpty()&&path.get(path.size()-1).equals(root))path.remove(path.size()-1);}if(path.isEmpty())throw new java.security.GeneralSecurityException("Cadeia vazia");java.security.cert.PKIXParameters params=new java.security.cert.PKIXParameters(anchors);params.setRevocationEnabled(false);java.security.cert.CertPathValidator.getInstance("PKIX").validate(cf.generateCertPath(path),params);s.append("PKIX local: cadeia validada com as raízes incorporadas (validade estrita).");}catch(Exception e){s.append("PKIX local: não validado (").append(e.getClass().getSimpleName()).append("). Certificados antigos podem exigir tratamento específico.");}try{org.json.JSONObject snapshot=statusSnapshot();org.json.JSONObject entries=snapshot.getJSONObject("entries");int listed=0;for(java.security.cert.Certificate cert:chain){String serial=((java.security.cert.X509Certificate)cert).getSerialNumber().toString(16);if(entries.has(serial)){listed++;s.append("\nStatus listado do certificado: ").append(entries.getJSONObject(serial).getString("status"));}}s.append("\nLista de revogação: ").append(listed==0?"Nenhum certificado da cadeia consta na cópia":"Certificados listados: "+listed).append("\nCópia obtida em: ").append(snapshot.getString("downloaded"));}catch(Exception e){s.append("\nRevogação: consulta local indisponível.");}return s.append("\nVerificação offline, sem garantia de atualização ou confiança externa. Não equivale a Play Integrity.").toString();}
 void attest(){if(attesting||updatingStatus)return;if(Build.VERSION.SDK_INT<24){Toast.makeText(this,"Requer Android 7 ou superior",Toast.LENGTH_LONG).show();return;}attesting=true;Toast.makeText(this,"Executando atestação local",Toast.LENGTH_SHORT).show();new Thread(()->{String result;String alias="checker_attest_"+java.util.UUID.randomUUID();try{java.security.KeyStore ks=java.security.KeyStore.getInstance("AndroidKeyStore");ks.load(null);try{byte[] challenge=new byte[32];new java.security.SecureRandom().nextBytes(challenge);java.security.KeyPairGenerator g=java.security.KeyPairGenerator.getInstance("EC","AndroidKeyStore");g.initialize(new android.security.keystore.KeyGenParameterSpec.Builder(alias,android.security.keystore.KeyProperties.PURPOSE_SIGN).setDigests(android.security.keystore.KeyProperties.DIGEST_SHA256).setAttestationChallenge(challenge).build());g.generateKeyPair();java.security.cert.Certificate[] chain=ks.getCertificateChain(alias);if(chain==null||chain.length==0)throw new IllegalStateException("Sem cadeia");java.security.cert.X509Certificate leaf=(java.security.cert.X509Certificate)chain[0];boolean ext=leaf.getExtensionValue("1.3.6.1.4.1.11129.2.1.17")!=null;boolean links=chain.length>1;boolean dates=true;for(java.security.cert.Certificate cert:chain){try{((java.security.cert.X509Certificate)cert).checkValidity();}catch(Exception e){dates=false;}}for(int j=0;j<chain.length-1;j++){try{chain[j].verify(chain[j+1].getPublicKey());}catch(Exception e){links=false;}}result="Certificados recebidos: "+chain.length+"\nExtensão Android Key Attestation: "+(ext?"Presente":"Ausente")+"\nAssinaturas entre certificados: "+(links?"Verificadas localmente":"Não confirmadas")+"\nValidade temporal dos certificados (relógio local): "+(dates?"Dentro do período":"Fora do período ou indisponível")+"\nConfiança externa: não validada.\n"+AttestationReader.describe(leaf,challenge)+"\n"+certificateDetails(chain)+"\n"+referenceCheck(chain)+"\n"+trustDiagnostics(chain)+"\nDados declarados pela atestação local, sem autenticação externa.";}finally{ks.deleteEntry(alias);}}catch(Exception e){result="Atestação indisponível: "+e.getClass().getSimpleName();}final String value=result;runOnUiThread(()->{attesting=false;getPreferences(0).edit().putString("attestation",value).putString("attestation_date",java.text.DateFormat.getDateTimeInstance().format(new java.util.Date())).apply();refresh();});}).start();}
 String securitySummary(){String k=getPreferences(0).getString("keyprobe","Não executado"),a=getPreferences(0).getString("attestation","Não executado");return "Keystore: "+(probing?"Em execução":k.contains("Assinatura local: validada")?"Assinatura validada localmente":k)+"\nAtestação: "+(attesting?"Em execução":a.equals("Não executado")?a:a.contains("Desafio local: Coincide")?"Desafio coincide localmente":"Consulte o relatório detalhado")+"\nConfiança externa e Play Integrity: não verificados.";}
 String patchComparison(){String a=getPreferences(0).getString("attestation","");if(attesting)return "Teste em execução.";if(!a.contains("Desafio local: Coincide"))return "Execute uma atestação com desafio coincidente antes de comparar.";java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?m)^Patch Android \\(atestado localmente\\): ([0-9]{4}-[0-9]{2})$").matcher(a);String declared=Build.VERSION.SECURITY_PATCH;if(!m.find()||declared==null||!declared.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))return "Datas comparáveis indisponíveis.";String att=m.group(1);int delta=(Integer.parseInt(declared.substring(0,4))-Integer.parseInt(att.substring(0,4)))*12+Integer.parseInt(declared.substring(5,7))-Integer.parseInt(att.substring(5,7));return "Android declarado: "+declared+"\nAtestação local: "+att+"\n"+(delta==0?"Mesmo mês de referência.":"Divergência: "+Math.abs(delta)+" meses; patch declarado "+(delta>0?"mais recente.":"mais antigo."))+"\nCompare com o firmware oficial e consulte o mantenedor da ROM. Evidência local, não autenticada externamente; não determina certificação.";}
 void statusRow(String title,String value,int color){LinearLayout row=new LinearLayout(this);row.setOrientation(0);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(10),dp(12),dp(10));TextView name=label(title,14,white);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));TextView status=label(value,14,color);status.setTypeface(null,Typeface.BOLD);row.addView(status);root.addView(row);report.append(title).append(": ").append(value).append("\n");}
 String romAdvice() {
     String attestation=getPreferences(0).getString("attestation","");
     StringBuilder result=new StringBuilder();
     if(!active("com.android.vending")||!active("com.google.android.gms")){
         result.append("A consulta Play Integrity requer a Play Store e os Serviços do Google Play ativos. Os testes locais continuam disponíveis.\n");
     }
     if(attesting)return result.append("Atestação em execução.").toString();
     if(attestation.contains("Verified Boot declarado: Unverified")
             ||attestation.contains("Verified Boot declarado: Failed")){
         result.append("A evidência local aponta falha ou ausência de verificação da inicialização.\n");
     }
     if(attestation.contains("Certificados listados:")){
         result.append("A cadeia contém um certificado listado. Atualize a lista e repita o teste.\n");
     }
     if(patchComparison().contains("Divergência:")){
         result.append("O patch declarado difere do patch extraído da atestação local.\n");
     }
     if(!attestation.contains("Desafio local: Coincide")){
         result.append("Execute o diagnóstico de segurança para obter evidências locais.\n");
     }
     return result.append("Confira a certificação Play Protect na Play Store. Bancos e jogos aplicam suas próprias verificações.").toString();
 }
 void dashboard(){if(tab!=0)return;String a=getPreferences(0).getString("attestation",""),k=getPreferences(0).getString("keyprobe","");card("Painel de segurança","Resultados locais • sem pontuação artificial de integridade",white);statusRow("Keystore",probing?"Executando":k.contains("Assinatura local: validada")?"Validado":"Não confirmado",!probing&&k.contains("Assinatura local: validada")?green:amber);statusRow("Cadeia PKIX",attesting?"Executando":a.contains("PKIX local: cadeia validada")?"Validada localmente":a.contains("PKIX local: não validado")?"Não validada":"Pendente",!attesting&&a.contains("PKIX local: cadeia validada")?green:amber);statusRow("Revogação (cópia)",attesting?"Executando":a.contains("Certificados listados:")?"Alerta":a.contains("Nenhum certificado da cadeia consta")?"Sem ocorrência":"Pendente",!attesting&&a.contains("Certificados listados:")?red:amber);statusRow("Verified Boot declarado",attesting?"Executando":a.contains("Verified Boot declarado: Unverified")?"Unverified":a.contains("Verified Boot declarado: Verified")?"Verified":a.contains("Verified Boot declarado: Failed")?"Failed":a.contains("Verified Boot declarado: SelfSigned")?"SelfSigned":"Pendente",amber);statusRow("Play Integrity oficial",officialBusy?"Executando":officialState.startsWith("Resposta do servidor")?"Resposta recebida":"Não confirmado",amber);card("Atualização da lista oficial",updatingStatus?"Baixando lista pública...":getPreferences(0).getString("status_update_result","Atualização opcional via HTTPS. Resultados anteriores mantêm a data da consulta."),white);button("Atualizar lista de revogação",()->updateStatus());button("Executar todos os testes locais",()->{securityProbe();attest();refresh();});}
 boolean officialBusy=false;
 private static final String DEFAULT_CLOUD_PROJECT_NUMBER = "557751074784";
 String officialState="Não consultado. Requer projeto Google Cloud com API habilitada e servidor de validação.";
 void officialRequest(){
     if(officialBusy)return;
     if(!active("com.android.vending")||!active("com.google.android.gms")){
         officialState="Consulta indisponível. Confira se a Play Store e os Serviços do Google Play estão ativos.";
         refresh();
         return;
     }
     LinearLayout fields=new LinearLayout(this);fields.setOrientation(1);android.widget.EditText projectInput=new android.widget.EditText(this),urlInput=new android.widget.EditText(this),secretInput=new android.widget.EditText(this);projectInput.setHint("Número do projeto Cloud");projectInput.setInputType(2);projectInput.setText(getPreferences(0).getString("cloud_project", DEFAULT_CLOUD_PROJECT_NUMBER));urlInput.setHint("URL HTTPS do servidor /verify");urlInput.setInputType(17);urlInput.setText(getPreferences(0).getString("integrity_endpoint",""));secretInput.setHint("Token de acesso do servidor");secretInput.setInputType(129);fields.addView(projectInput);fields.addView(urlInput);fields.addView(secretInput);android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("Consulta oficial").setMessage("Envia o token de integridade ao servidor HTTPS informado. Use somente seu servidor confiável. A credencial de acesso não será salva.").setView(fields).setNegativeButton("Cancelar",null).setPositiveButton("Consultar",null).create();
 dialog.show();
 dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
 long project;final java.net.URL endpoint;final String secret=secretInput.getText().toString().trim();
 try {
     project=Long.parseLong(projectInput.getText().toString().trim());
     if(project<=0)throw new NumberFormatException();
 } catch(NumberFormatException e) {
     projectInput.setError("Confira o número do projeto Cloud.");
     projectInput.requestFocus();
     return;
 }
 try {
     java.net.URI address=new java.net.URI(urlInput.getText().toString().trim());
     if(!"https".equalsIgnoreCase(address.getScheme())||address.getHost()==null
             ||address.getRawUserInfo()!=null||address.getRawQuery()!=null||address.getRawFragment()!=null
             ||address.getPort()>65535)throw new IllegalArgumentException();
     String host=address.getHost().toLowerCase(java.util.Locale.ROOT);
     String path=address.getRawPath();
     if(host.endsWith(".trycloudflare.com")&&(path.isEmpty()||"/".equals(path))){
         address=address.resolve("/verify");
     }
     endpoint=address.toURL();
 } catch(java.net.URISyntaxException|java.net.MalformedURLException|IllegalArgumentException e) {
     urlInput.setError("Cole a URL HTTPS completa do servidor, sem reticências.");
     urlInput.requestFocus();
     return;
 }
 if(!secret.matches("[!-~]{16,}")){
     secretInput.setError("Cole o token inteiro, em uma única linha e sem espaços.");
     secretInput.requestFocus();
     return;
 }
 if(officialBusy)return;
 dialog.dismiss();
 getPreferences(0).edit().putString("cloud_project",Long.toString(project)).putString("integrity_endpoint",endpoint.toString()).apply();officialBusy=true;officialState="Preparando solicitação oficial...";refresh();try{com.google.android.play.core.integrity.StandardIntegrityManager manager=com.google.android.play.core.integrity.IntegrityManagerFactory.createStandard(getApplicationContext());manager.prepareIntegrityToken(com.google.android.play.core.integrity.StandardIntegrityManager.PrepareIntegrityTokenRequest.builder().setCloudProjectNumber(project).build()).addOnSuccessListener(provider->{byte[] random=new byte[32];new java.security.SecureRandom().nextBytes(random);String hash=android.util.Base64.encodeToString(random,11);provider.request(com.google.android.play.core.integrity.StandardIntegrityManager.StandardIntegrityTokenRequest.builder().setRequestHash(hash).build()).addOnSuccessListener(token->verifyRemote(endpoint,secret,token.token(),hash)).addOnFailureListener(e->officialFailure(e));}).addOnFailureListener(e->officialFailure(e));}catch(Exception e){officialFailure(e);}});}

 void verifyRemote(java.net.URL endpoint,String secret,String token,String hash){officialState="Validando no servidor...";refresh();new Thread(()->{String result;int status=0;javax.net.ssl.HttpsURLConnection conn=null;try{conn=(javax.net.ssl.HttpsURLConnection)endpoint.openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(15000);conn.setReadTimeout(30000);conn.setRequestMethod("POST");conn.setDoOutput(true);conn.setRequestProperty("Content-Type","application/json");conn.setRequestProperty("Authorization","Bearer "+secret);byte[] body=new org.json.JSONObject().put("token",token).put("requestHash",hash).toString().getBytes("UTF-8");try(java.io.OutputStream out=conn.getOutputStream()){out.write(body);}status=conn.getResponseCode();if(status!=200)throw new java.io.IOException("Resposta HTTP inesperada");java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();try(java.io.InputStream in=conn.getInputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>65536)throw new java.io.IOException("Limite");out.write(b,0,n);}}org.json.JSONObject response=new org.json.JSONObject(out.toString("UTF-8"));org.json.JSONArray labels=response.getJSONArray("deviceRecognitionVerdict");StringBuilder s=new StringBuilder("Resposta do servidor configurado (confiança depende do servidor).");for(String level:new String[]{"BASIC","DEVICE","STRONG"}){boolean found=false;for(int i=0;i<labels.length();i++)if(("MEETS_"+level+"_INTEGRITY").equals(labels.getString(i)))found=true;s.append("\n").append(level).append(": ").append(found?"Retornado":"Não retornado");}String appRecognition=response.getString("appRecognitionVerdict");
 s.append("\nReconhecimento do app: ").append(appRecognition);
 if("UNRECOGNIZED_VERSION".equals(appRecognition)){
     s.append("\nO Google Play não reconheceu o pacote ou a assinatura do APK instalado.");
 }
 s.append("\nData Google (ms): ").append(response.getLong("timestampMillis")).append("\nNão equivale à certificação Play Protect.");result=s.toString();}catch(Exception e){result="Validação indisponível: "+(status>0&&status!=200?"HTTP "+status:e.getClass().getSimpleName())+". Nenhum nível confirmado.";}finally{if(conn!=null)conn.disconnect();}final String display=result;runOnUiThread(()->{officialBusy=false;officialState=display;refresh();});}).start();}

 void officialFailure(Exception e){officialBusy=false;officialState="Solicitação falhou: "+e.getClass().getSimpleName()+(e instanceof com.google.android.play.core.integrity.StandardIntegrityException?" (código "+((com.google.android.play.core.integrity.StandardIntegrityException)e).getErrorCode()+")":"")+". Nenhum verdict confirmado.";refresh();}
 void refresh(){root.removeAllViews();report=new StringBuilder();TextView title=label("Universal Play Store Checker",26,white);title.setTypeface(null,Typeface.BOLD);root.addView(title);root.addView(label("VERSÃO 20.1 • PLAY INTEGRITY PRO",13,green));
 if(tab==0)button("Ferramentas de diagnóstico",()->showDiagnosticMenu());
 if(tab==0)button("Ver atualizações",()->openCheckerUpdates());
 LinearLayout nav=new LinearLayout(this);String[] tabs={"Tudo","Aparelho","Google","Ajuda","Histórico"};for(int j=0;j<tabs.length;j++){final int idx=j;Button n=new Button(this);n.setText(tabs[j]);n.setAllCaps(false);n.setTextSize(11);n.setTextColor(j==tab?0xffe0ccff:white);n.setBackgroundColor(j==tab?0xff59448b:0xff29203e);nav.addView(n,new LinearLayout.LayoutParams(0,dp(48),1));n.setOnClickListener(v->{tab=idx;refresh();scroll.scrollTo(0,0);});}root.addView(nav);
 section=0;
 dashboard();
 card("Resumo do diagnóstico","Play Store ativa: "+(active("com.android.vending")?"Sim":"Não")+"\nServiços Google ativos: "+(active("com.google.android.gms")?"Sim":"Não")+"\nCertificação (manual): "+getPreferences(0).getString("cert","Não informado")+"\nIntegridade: "+(getPreferences(0).contains("integrity")?"Registro manual disponível":"Sem registro"),white);
 card("Central de testes locais",securitySummary(),white);
 if(tab==0)button("Executar diagnóstico de segurança",()->{securityProbe();attest();refresh();});
 section=1;
 card("Identificação do aparelho","Modelo: "+Build.MODEL+"\nFabricante: "+Build.MANUFACTURER+"\nCodinome: "+Build.DEVICE+"\nProduto: "+Build.PRODUCT+"\nAndroid: "+Build.VERSION.RELEASE+" (API "+Build.VERSION.SDK_INT+")\nBuild: "+Build.DISPLAY+"\nPatch de segurança: "+Build.VERSION.SECURITY_PATCH,white);
 card("Informações do sistema","Tipo de build: "+Build.TYPE+"\nTags: "+Build.TAGS+"\nEsses dados são declarados pelo Android e podem ser modificados. Root e bootloader: não verificados.",white);
 card("Recursos de segurança","Bloqueio de tela configurado: "+(((android.app.KeyguardManager)getSystemService(KEYGUARD_SERVICE)).isDeviceSecure()?"Sim":"Não")+"\nDepuração USB (configuração declarada): "+(android.provider.Settings.Global.getInt(getContentResolver(),android.provider.Settings.Global.ADB_ENABLED,0)==1?"Ativada":"Desativada ou indisponível")+"\nRoot e bootloader: estado não confirmado. Estes sinais não substituem atestação.",white);
 card("Teste criptográfico Android Keystore",getPreferences(0).getString("keyprobe","Ainda não executado.")+"\nTeste local de geração, assinatura e verificação de chave temporária. Não comprova certificação, Verified Boot ou Play Integrity.",white);
 if(tab==0||tab==1)button("Testar segurança criptográfica",()->securityProbe());
 card("Android Key Attestation",getPreferences(0).getString("attestation","Ainda não executado.")+"\n"+getPreferences(0).getString("attestation_date","")+"\nEvidência local, sem validação de confiança externa. Não equivale ao Play Integrity.",amber);
 if(tab==0||tab==1)button("Executar atestação de chave",()->attest());
 card("Comparação de patches de segurança",patchComparison(),amber);
 card("Arquitetura e compatibilidade","ABIs declaradas: "+android.text.TextUtils.join(", ",Build.SUPPORTED_ABIS)+"\nRAM total acessível ao sistema: "+memoryMb()+" MB\nSuporte a aplicativos depende também dos requisitos de cada desenvolvedor.",white);
 android.os.StatFs fs=new android.os.StatFs(getFilesDir().getAbsolutePath());
 PackageManager pm=getPackageManager();
 card("Recursos e armazenamento","Espaço livre interno: "+(fs.getAvailableBytes()/1073741824L)+" GB\nNFC: "+(pm.hasSystemFeature(PackageManager.FEATURE_NFC)?"Declarado":"Não declarado")+"\nVulkan: "+(pm.hasSystemFeature("android.hardware.vulkan.version")?"Declarado":"Não declarado")+"\nOpenGL ES: "+((android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE)).getDeviceConfigurationInfo().getGlEsVersion(),white);
 card("Compilação do Android","Identificação declarada: "+Build.DISPLAY+"\nFingerprint declarado: "+Build.FINGERPRINT,white);
 section=2;
 service("Google Play Store","com.android.vending");service("Google Play Services","com.google.android.gms");
 card("Certificação Play Protect","Consulte o status do aparelho na Play Store.",amber);
 if(tab==0||tab==2)button("Consultar certificação na Play Store",()->showCertificationGuide());
 String saved=getPreferences(0).getString("cert","Não informado");String date=getPreferences(0).getString("cert_date","");
 card("Registro manual da certificação",saved+"\n"+date+"\nInformado pelo usuário; não é uma consulta ao Google.",amber);
 if(tab==0||tab==2)button("Registrar resultado da Play Store",()->{String[] options={"Certificado","Não certificado","Não informado"};new android.app.AlertDialog.Builder(this).setTitle("Resultado exibido na Play Store").setItems(options,(dialog,which)->{getPreferences(0).edit().putString("cert",options[which]).putString("cert_date",java.text.DateFormat.getDateTimeInstance().format(new java.util.Date())).apply();refresh();}).show();});
 card("API oficial Play Integrity",officialState,amber);
 if(tab==0||tab==2)button("Solicitar token oficial",()->officialRequest());
 card("Teste oficial do Google","A Play Store oferece um teste de integridade nas opções de desenvolvedor. Nosso aplicativo orienta a consulta; não intercepta nem autentica os resultados.",white);
 if(tab==0||tab==2)button("Executar teste oficial • instruções",()->new android.app.AlertDialog.Builder(this).setTitle("Teste de integridade na Play Store").setMessage("1. Abra a Play Store e toque no perfil.\n2. Configurações > Sobre. Toque sete vezes na versão da Play Store.\n3. Configurações > Geral > Opções do desenvolvedor.\n4. Em Play Integrity, toque em Verificar integridade.\n5. Volte aqui e registre o resultado observado.").setPositiveButton("Abrir Play Store",(a,b2)->openStore()).setNegativeButton("Voltar",null).show());
 
 card("Níveis de integridade • registro manual",integrityReport(),amber);
 if(tab==0||tab==2){button("Registrar BASIC / DEVICE / STRONG",()->recordIntegrity());button("Limpar registro de integridade",()->{getPreferences(0).edit().remove("integrity").remove("integrity_date").apply();refresh();});}
 section=3;
 card("Diagnóstico da ROM instalada",romAdvice(),amber);
 if(tab==0||tab==2)button("Ler estrutura de XML",()->pickAttestationXml());
 card("Recomendações personalizadas",advice(),white);
 card("Central de compatibilidade • jogos e bancos",compatibilityReport(),white);
 card("Central de soluções","1. Confirme a certificação nas configurações da Play Store.\n2. Atualize os serviços Google por canais oficiais.\n3. Se houver divergência de modelo, consulte o mantenedor da ROM.\n4. Para requisitos de bancos e jogos, consulte o suporte do aplicativo.\nNão instale XMLs de certificação nem bloqueie o bootloader com uma ROM incompatível.",white);
 section=4;
 card("Comparação dos diagnósticos",compareHistory(),white);
 card("Histórico local",history(),white);
 if(tab==0||tab==4){button("Salvar diagnóstico no histórico",()->saveSnapshot());button("Apagar histórico",()->new android.app.AlertDialog.Builder(this).setMessage("Apagar todos os registros locais?").setPositiveButton("Apagar",(d2,w)->{getPreferences(0).edit().remove("history").apply();refresh();}).setNegativeButton("Cancelar",null).show());}
 button("Compartilhar relatório",()->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,report.toString());startActivity(Intent.createChooser(i,"Compartilhar diagnóstico"));});
 button("Abrir Play Store",()->openStore());button("Atualizar diagnóstico",()->refresh());button("Copiar relatório",()->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("Diagnóstico",report.toString()));Toast.makeText(this,"Relatório copiado",Toast.LENGTH_SHORT).show();});
 root.addView(label("Sem root. Rede apenas para atualização voluntária da lista pública. O relatório permanece local até você compartilhar.",13,white));}
 void handleSharedIntegrity(android.content.Intent intent) {
     if(intent==null||!android.content.Intent.ACTION_SEND.equals(intent.getAction()))return;
     CharSequence shared=intent.getCharSequenceExtra(android.content.Intent.EXTRA_TEXT);
     if(shared==null||shared.length()>8192){
         Toast.makeText(this,"Compartilhe o resultado da Play Store como texto.",Toast.LENGTH_LONG).show();
         return;
     }
     java.util.regex.Matcher labels=java.util.regex.Pattern.compile(
             "(?m)^\\s*Labels:\\s*\\[([^\\]]*)\\]").matcher(shared);
     if(!labels.find()){
         Toast.makeText(this,"Nenhuma lista de níveis encontrada no texto compartilhado.",Toast.LENGTH_LONG).show();
         return;
     }
     boolean[] checked=new boolean[3];
     for(String label:labels.group(1).split(",")){
         switch(label.trim()){
             case "MEETS_BASIC_INTEGRITY": checked[0]=true; break;
             case "MEETS_DEVICE_INTEGRITY": checked[1]=true; break;
             case "MEETS_STRONG_INTEGRITY": checked[2]=true; break;
         }
     }
     recordIntegrity(checked,"Confirmar registro manual do teste da Play Store");
 }

 private static final int PICK_ATTESTATION_XML=410;
 private static final int MAX_XML_BYTES=256*1024;

 private void pickAttestationXml() {
     android.content.Intent picker=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
     picker.addCategory(android.content.Intent.CATEGORY_OPENABLE);
     picker.setType("*/*");
     try {
         startActivityForResult(picker,PICK_ATTESTATION_XML);
     } catch(android.content.ActivityNotFoundException e) {
         Toast.makeText(this,"Seletor de arquivos indisponível.",Toast.LENGTH_LONG).show();
     }
 }

 @Override protected void onActivityResult(int requestCode,int resultCode,android.content.Intent data){
     super.onActivityResult(requestCode,resultCode,data);
     if(requestCode!=PICK_ATTESTATION_XML||resultCode!=RESULT_OK)return;
     android.net.Uri uri=data==null?null:data.getData();
     if(uri==null||!"content".equals(uri.getScheme())){
         Toast.makeText(this,"O seletor não entregou um arquivo disponível. Tente pela pasta Downloads.",Toast.LENGTH_LONG).show();
         return;
     }
     new Thread(()->{
         String summary;
         try(java.io.InputStream source=getContentResolver().openInputStream(uri)){
             if(source==null)throw new java.io.IOException();
             summary=describeAttestationXml(source);
         } catch(XmlSizeLimitException e) {
             summary="O arquivo excede o limite de 256 KB.";
         } catch(org.xmlpull.v1.XmlPullParserException e) {
             summary="Não foi possível interpretar o XML. Confira se o arquivo está completo."
                     +(e.getLineNumber()>0?" Linha: "+e.getLineNumber()+".":"");
         } catch(java.io.IOException|SecurityException e) {
             summary="O Android não conseguiu abrir ou ler o arquivo. Tente selecionar uma cópia local em Downloads.";
         }
         String message=summary;
         runOnUiThread(()->{
             if(!isFinishing()&&!isDestroyed()){
                 new android.app.AlertDialog.Builder(this)
                         .setTitle("Estrutura do XML")
                         .setMessage(message)
                         .setPositiveButton("Fechar",null)
                         .show();
             }
         });
     }).start();
 }

 private static final class XmlSizeLimitException extends java.io.IOException {}

 private static String describeAttestationXml(java.io.InputStream source)
         throws java.io.IOException,org.xmlpull.v1.XmlPullParserException {
     java.io.InputStream limited=new java.io.FilterInputStream(source){
         private int remaining=MAX_XML_BYTES;
         @Override public int read() throws java.io.IOException {
             int value=in.read();
             if(value!=-1&&remaining--==0)throw new XmlSizeLimitException();
             return value;
         }
         @Override public int read(byte[] buffer,int offset,int length) throws java.io.IOException {
             int count=in.read(buffer,offset,Math.min(length,remaining+1));
             if(count>remaining)throw new XmlSizeLimitException();
             if(count>0)remaining-=count;
             return count;
         }
     };
     org.xmlpull.v1.XmlPullParser parser=android.util.Xml.newPullParser();
     if(parser.getFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_DOCDECL)){
         parser.setFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_DOCDECL,false);
     }
     parser.setInput(limited,null);
     int keyboxes=0,certificates=0;
     boolean foundRoot=false,attestationRoot=false,privateKey=false;
     for(int event=parser.nextToken();event!=org.xmlpull.v1.XmlPullParser.END_DOCUMENT;event=parser.nextToken()){
         if(event==org.xmlpull.v1.XmlPullParser.DOCDECL){
             return "A leitura de XML com declaração DOCTYPE está desativada.";
         }
         if(parser.getDepth()>64)return "O XML ultrapassa o limite de 64 níveis de elementos.";
         if(event!=org.xmlpull.v1.XmlPullParser.START_TAG)continue;
         String name=parser.getName();
         if(!foundRoot){
             foundRoot=true;
             attestationRoot="AndroidAttestation".equals(name);
         }
         switch(name){
             case "Keybox": keyboxes++; break;
             case "Certificate": certificates++; break;
             case "PrivateKey": privateKey=true; break;
         }
     }
     if(!foundRoot)return "O arquivo não contém um elemento XML.";
     if(!attestationRoot)return "XML válido. A raiz esperada para um keybox é AndroidAttestation.";
     return "Formato: AndroidAttestation"
             +"\nEntradas Keybox: "+keyboxes
             +"\nElementos Certificate: "+certificates
             +"\nElemento PrivateKey: "+(privateKey?"presente":"ausente")
             +"\n\nContagem de elementos do XML. A certificação Play Protect é consultada na Play Store.";
 }

 @Override protected void onNewIntent(android.content.Intent intent){
     super.onNewIntent(intent);
     handleSharedIntegrity(intent);
 }

 @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(0xff160f29);getWindow().setNavigationBarColor(0xff160f29);scroll=new ScrollView(this);scroll.setBackgroundColor(0xff160f29);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(20),dp(18),dp(20));scroll.addView(root);setContentView(scroll);if(Build.VERSION.SDK_INT>=35){scroll.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});scroll.requestApplyInsets();}refresh();if(state==null)handleSharedIntegrity(getIntent());}
}