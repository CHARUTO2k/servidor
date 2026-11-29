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
 LinearLayout root; StringBuilder report; int green=0xff72e2a5, amber=0xffffcf70, red=0xffff9999, white=0xffedf3fa;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
 TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(4),0,dp(4));return t;}
 void card(String title,String body,int color){LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(12),dp(16),dp(12));GradientDrawable bg=new GradientDrawable();bg.setColor(0xff202d3c);bg.setCornerRadius(dp(16));box.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);root.addView(box,lp);TextView h=label(title,18,color);h.setTypeface(null,Typeface.BOLD);box.addView(h);box.addView(label(body,15,white));report.append(title).append("\n").append(body).append("\n\n");}
 void button(String title,Runnable action){Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setOnClickListener(v->action.run());root.addView(b);}
 void service(String title,String pkg){try{PackageInfo p=getPackageManager().getPackageInfo(pkg,0);boolean enabled=p.applicationInfo!=null&&p.applicationInfo.enabled;card(title,(enabled?"Ativo":"Desativado")+"\nVersão: "+p.versionName,enabled?green:amber);}catch(PackageManager.NameNotFoundException e){card(title,"Não encontrado",red);}catch(Exception e){card(title,"Não foi possível consultar",amber);}}
 void openStore(){try{Intent i=getPackageManager().getLaunchIntentForPackage("com.android.vending");if(i!=null){startActivity(i);return;}}catch(Exception ignored){}Toast.makeText(this,"Play Store indisponível",Toast.LENGTH_LONG).show();}
 void refresh(){root.removeAllViews();report=new StringBuilder();TextView title=label("Universal Play Store Checker",26,white);title.setTypeface(null,Typeface.BOLD);root.addView(title);root.addView(label("VERSÃO 2.0 • DIAGNÓSTICO LOCAL",13,green));
 card("Identificação do aparelho","Modelo: "+Build.MODEL+"\nFabricante: "+Build.MANUFACTURER+"\nCodinome: "+Build.DEVICE+"\nProduto: "+Build.PRODUCT+"\nAndroid: "+Build.VERSION.RELEASE+" (API "+Build.VERSION.SDK_INT+")\nBuild: "+Build.DISPLAY+"\nPatch de segurança: "+Build.VERSION.SECURITY_PATCH,white);
 String m=Build.MODEL.toLowerCase(Locale.ROOT),d=Build.DEVICE.toLowerCase(Locale.ROOT),b=Build.DISPLAY.toLowerCase(Locale.ROOT);
 boolean mismatch=(m.contains("sm-g781")&&(d.equals("dm1q")||b.contains("s911b")))||(m.contains("pixel 9a")&&!d.equals("tegu"))||(m.equals("pixel 9 pro")&&!d.equals("caiman"));
 card("Coerência das propriedades",mismatch?"Possível divergência entre modelo, codinome ou build. Pode ocorrer em ROMs modificadas. Não comprova fraude, root ou defeito.":"Nenhuma divergência nas regras conhecidas (Pixel 9a, Pixel 9 Pro e Galaxy S20 FE/S23). Não é validação universal.",mismatch?amber:white);
 card("Informações do sistema","Tipo de build: "+Build.TYPE+"\nTags: "+Build.TAGS+"\nEsses dados são declarados pelo Android e podem ser modificados. Root e bootloader: não verificados.",white);
 service("Google Play Store","com.android.vending");service("Google Play Services","com.google.android.gms");
 card("Certificação Play Protect","Não verificada automaticamente. Abra a Play Store > Perfil > Configurações > Sobre > Certificação do Play Protect.",amber);
 card("Play Integrity","Não consultado. A API oficial requer configuração própria e validação no servidor. A presença dos serviços Google não comprova integridade.",amber);
 card("Jogos e bancos","Compatibilidade não testada. Cada aplicativo pode exigir certificação, integridade ou outros requisitos. Este diagnóstico não modifica o sistema.",white);
 button("Abrir Play Store",()->openStore());button("Atualizar diagnóstico",()->refresh());button("Copiar relatório",()->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("Diagnóstico",report.toString()));Toast.makeText(this,"Relatório copiado",Toast.LENGTH_SHORT).show();});
 root.addView(label("Sem root, sem permissões de rede. O relatório fica no aparelho até você decidir compartilhá-lo.",13,white));}
 @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(0xff101923);getWindow().setNavigationBarColor(0xff101923);ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff101923);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(20),dp(18),dp(20));scroll.addView(root);setContentView(scroll);if(Build.VERSION.SDK_INT>=35){scroll.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});scroll.requestApplyInsets();}refresh();}
}