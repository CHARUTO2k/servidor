package org.universal.playchecker;
import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.widget.*;
import android.content.Intent;
public class MainActivity extends Activity {
 boolean installed(String p){try{return getPackageManager().getApplicationInfo(p,0).enabled;}catch(Exception e){return false;}}
 public void onCreate(Bundle b){super.onCreate(b);
 ScrollView s=new ScrollView(this); LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(32,64,32,48); s.addView(l); setContentView(s);
 TextView t=new TextView(this); t.setTextSize(18); t.setText("Universal Play Store Checker\n\nModelo: "+Build.MODEL+"\nFabricante: "+Build.MANUFACTURER+"\nDispositivo: "+Build.DEVICE+"\nAndroid: "+Build.VERSION.RELEASE+"\nBuild: "+Build.DISPLAY+"\n\nPlay Store ativa: "+(installed("com.android.vending")?"Sim":"Não")+"\nGoogle Play Services ativo: "+(installed("com.google.android.gms")?"Sim":"Não")+"\n\nCertificação: não verificada. Abra Play Store > Perfil > Configurações > Sobre.\n\nPlay Integrity: não verificado. Bancos e jogos podem aplicar verificações próprias. Este aplicativo não altera a certificação nem envia dados."); l.addView(t);
 Button p=new Button(this); p.setText("Abrir Play Store"); p.setOnClickListener(v->{Intent i=getPackageManager().getLaunchIntentForPackage("com.android.vending"); if(i!=null)startActivity(i);else Toast.makeText(this,"Play Store indisponível",Toast.LENGTH_LONG).show();}); l.addView(p);
 }
}