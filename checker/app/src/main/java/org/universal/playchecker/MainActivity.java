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
 LinearLayout root; int tab=0, section=0; ScrollView scroll; StringBuilder report; int green=0xff72e2a5, amber=0xffffcf70, red=0xffff9999, white=0xffedf3fa;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
 TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(4),0,dp(4));return t;}
 void card(String title,String body,int color){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(12),dp(16),dp(12));GradientDrawable bg=new GradientDrawable();bg.setColor(0xff202d3c);bg.setCornerRadius(dp(16));box.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);if(tab==0||tab==section)root.addView(box,lp);TextView h=label(title,18,color);h.setTypeface(null,Typeface.BOLD);box.addView(h);box.addView(label(body,15,white));report.append(title).append("\n").append(body).append("\n\n");}
 void button(String title,Runnable action){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextColor(white);GradientDrawable bg=new GradientDrawable();bg.setColor(0xff30475b);bg.setCornerRadius(dp(12));b.setBackground(bg);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(48));bp.bottomMargin=dp(8);b.setLayoutParams(bp);b.setOnClickListener(v->action.run());root.addView(b);}
 void service(String title,String pkg){try{PackageInfo p=getPackageManager().getPackageInfo(pkg,0);boolean enabled=p.applicationInfo!=null&&p.applicationInfo.enabled;card(title,(enabled?"Ativo":"Desativado")+"\nVersão: "+p.versionName,enabled?green:amber);}catch(PackageManager.NameNotFoundException e){card(title,"Não encontrado",red);}catch(Exception e){card(title,"Não foi possível consultar",amber);}}
 void openStore(){try{Intent i=getPackageManager().getLaunchIntentForPackage("com.android.vending");if(i!=null){startActivity(i);return;}}catch(Exception ignored){}Toast.makeText(this,"Play Store indisponível",Toast.LENGTH_LONG).show();}
 long memoryMb(){android.app.ActivityManager.MemoryInfo mi=new android.app.ActivityManager.MemoryInfo();((android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);return mi.totalMem/1048576L;}
 String integrityReport(){return getPreferences(0).getString("integrity","BASIC: não informado\nDEVICE: não informado\nSTRONG: não informado")+"\n"+getPreferences(0).getString("integrity_date","")+"\nRegistro informado pelo usuário, não autenticado pelo aplicativo. Não garante acesso a bancos ou jogos.";}
 void recordIntegrity(){String[] levels={"BASIC","DEVICE","STRONG"};boolean[] checked={false,false,false};new android.app.AlertDialog.Builder(this).setTitle("Marque os níveis retornados pelo Google").setMultiChoiceItems(levels,checked,(dialog,which,on)->checked[which]=on).setPositiveButton("Registrar teste concluído",(dialog,which)->{StringBuilder s=new StringBuilder();for(int j=0;j<3;j++)s.append(levels[j]).append(checked[j]?": retornado":": não retornado").append("\n");getPreferences(0).edit().putString("integrity",s.toString()).putString("integrity_date",java.text.DateFormat.getDateTimeInstance().format(new java.util.Date())).apply();refresh();}).setNegativeButton("Cancelar / teste indisponível",null).show();}
 void refresh(){root.removeAllViews();report=new StringBuilder();TextView title=label("Universal Play Store Checker",26,white);title.setTypeface(null,Typeface.BOLD);root.addView(title);root.addView(label("VERSÃO 5.0 • DIAGNÓSTICO LOCAL",13,green));
 LinearLayout nav=new LinearLayout(this);String[] tabs={"Tudo","Aparelho","Google","Ajuda"};for(int j=0;j<tabs.length;j++){final int idx=j;Button n=new Button(this);n.setText(tabs[j]);n.setAllCaps(false);n.setTextSize(11);n.setTextColor(j==tab?green:white);n.setBackgroundColor(0xff202d3c);nav.addView(n,new LinearLayout.LayoutParams(0,dp(48),1));n.setOnClickListener(v->{tab=idx;refresh();scroll.scrollTo(0,0);});}root.addView(nav);
 section=1;
 card("Identificação do aparelho","Modelo: "+Build.MODEL+"\nFabricante: "+Build.MANUFACTURER+"\nCodinome: "+Build.DEVICE+"\nProduto: "+Build.PRODUCT+"\nAndroid: "+Build.VERSION.RELEASE+" (API "+Build.VERSION.SDK_INT+")\nBuild: "+Build.DISPLAY+"\nPatch de segurança: "+Build.VERSION.SECURITY_PATCH,white);
 String m=Build.MODEL.toLowerCase(Locale.ROOT),d=Build.DEVICE.toLowerCase(Locale.ROOT),b=Build.DISPLAY.toLowerCase(Locale.ROOT);
 boolean mismatch=(m.contains("sm-g781")&&(d.equals("dm1q")||b.contains("s911b")))||(m.contains("pixel 9a")&&!d.equals("tegu"))||(m.equals("pixel 9 pro")&&!d.equals("caiman"));
 card("Coerência das propriedades",mismatch?"Possível divergência entre modelo, codinome ou build. Pode ocorrer em ROMs modificadas. Não comprova fraude, root ou defeito.":"Nenhuma divergência nas regras conhecidas (Pixel 9a, Pixel 9 Pro e Galaxy S20 FE/S23). Não é validação universal.",mismatch?amber:white);
 card("Informações do sistema","Tipo de build: "+Build.TYPE+"\nTags: "+Build.TAGS+"\nEsses dados são declarados pelo Android e podem ser modificados. Root e bootloader: não verificados.",white);
 card("Recursos de segurança","Bloqueio de tela configurado: "+(((android.app.KeyguardManager)getSystemService(KEYGUARD_SERVICE)).isDeviceSecure()?"Sim":"Não")+"\nDepuração USB (configuração declarada): "+(android.provider.Settings.Global.getInt(getContentResolver(),android.provider.Settings.Global.ADB_ENABLED,0)==1?"Ativada":"Desativada ou indisponível")+"\nRoot e bootloader: estado não confirmado. Estes sinais não substituem atestação.",white);
 card("Arquitetura e compatibilidade","ABIs declaradas: "+android.text.TextUtils.join(", ",Build.SUPPORTED_ABIS)+"\nRAM total acessível ao sistema: "+memoryMb()+" MB\nSuporte a aplicativos depende também dos requisitos de cada desenvolvedor.",white);
 android.os.StatFs fs=new android.os.StatFs(getFilesDir().getAbsolutePath());
 PackageManager pm=getPackageManager();
 card("Recursos e armazenamento","Espaço livre interno: "+(fs.getAvailableBytes()/1073741824L)+" GB\nNFC: "+(pm.hasSystemFeature(PackageManager.FEATURE_NFC)?"Declarado":"Não declarado")+"\nVulkan: "+(pm.hasSystemFeature("android.hardware.vulkan.version")?"Declarado":"Não declarado")+"\nOpenGL ES: "+((android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE)).getDeviceConfigurationInfo().getGlEsVersion(),white);
 section=2;
 service("Google Play Store","com.android.vending");service("Google Play Services","com.google.android.gms");
 card("Certificação Play Protect","Não verificada automaticamente. Abra a Play Store > Perfil > Configurações > Sobre > Certificação do Play Protect.",amber);
 String saved=getPreferences(0).getString("cert","Não informado");String date=getPreferences(0).getString("cert_date","");
 card("Registro manual da certificação",saved+"\n"+date+"\nInformado pelo usuário; não é uma consulta ao Google.",amber);
 if(tab==0||tab==2)button("Registrar resultado da Play Store",()->{String[] options={"Certificado","Não certificado","Não informado"};new android.app.AlertDialog.Builder(this).setTitle("Resultado exibido na Play Store").setItems(options,(dialog,which)->{getPreferences(0).edit().putString("cert",options[which]).putString("cert_date",java.text.DateFormat.getDateTimeInstance().format(new java.util.Date())).apply();refresh();}).show();});
 card("Teste oficial do Google","A Play Store oferece um teste de integridade nas opções de desenvolvedor. Nosso aplicativo orienta a consulta; não intercepta nem autentica os resultados.",white);
 if(tab==0||tab==2)button("Executar teste oficial • instruções",()->new android.app.AlertDialog.Builder(this).setTitle("Teste de integridade na Play Store").setMessage("1. Abra a Play Store e toque no perfil.\n2. Configurações > Sobre. Toque sete vezes na versão da Play Store.\n3. Configurações > Geral > Opções do desenvolvedor.\n4. Em Play Integrity, toque em Verificar integridade.\n5. Volte aqui e registre o resultado observado.").setPositiveButton("Abrir Play Store",(a,b2)->openStore()).setNegativeButton("Voltar",null).show());
 
 card("Níveis de integridade • registro manual",integrityReport(),amber);
 if(tab==0||tab==2){button("Registrar BASIC / DEVICE / STRONG",()->recordIntegrity());button("Limpar registro de integridade",()->{getPreferences(0).edit().remove("integrity").remove("integrity_date").apply();refresh();});}
 section=3;
 card("Jogos e bancos","Compatibilidade não testada. Cada aplicativo pode exigir certificação, integridade ou outros requisitos. Este diagnóstico não modifica o sistema.",white);
 card("Central de soluções","1. Confirme a certificação nas configurações da Play Store.\n2. Atualize os serviços Google por canais oficiais.\n3. Se houver divergência de modelo, consulte o mantenedor da ROM.\n4. Para requisitos de bancos e jogos, consulte o suporte do aplicativo.\nNão instale XMLs de certificação nem bloqueie o bootloader com uma ROM incompatível.",white);
 button("Compartilhar relatório",()->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,report.toString());startActivity(Intent.createChooser(i,"Compartilhar diagnóstico"));});
 button("Abrir Play Store",()->openStore());button("Atualizar diagnóstico",()->refresh());button("Copiar relatório",()->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("Diagnóstico",report.toString()));Toast.makeText(this,"Relatório copiado",Toast.LENGTH_SHORT).show();});
 root.addView(label("Sem root, sem permissões de rede. O relatório fica no aparelho até você decidir compartilhá-lo.",13,white));}
 @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(0xff101923);getWindow().setNavigationBarColor(0xff101923);scroll=new ScrollView(this);scroll.setBackgroundColor(0xff101923);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(20),dp(18),dp(20));scroll.addView(root);setContentView(scroll);if(Build.VERSION.SDK_INT>=35){scroll.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});scroll.requestApplyInsets();}refresh();}
}