package org.universal.playchecker;
import java.util.Arrays;
import java.security.cert.X509Certificate;
final class AttestationReader {
 static final class Node {
  int tag, cls; byte[] value;
  Node(int t,int c,byte[] v){tag=t;cls=c;value=v;}
  Node[] children(){java.util.ArrayList<Node> a=new java.util.ArrayList<>();int[] p={0};while(p[0]<value.length){if(a.size()>256)throw new IllegalArgumentException();a.add(read(value,p));}return a.toArray(new Node[0]);}
  int number(){if(value.length==0||value.length>4)throw new IllegalArgumentException();return new java.math.BigInteger(value).intValue();}
 }
 static int oct(byte[] b,int[] p){if(p[0]>=b.length)throw new IllegalArgumentException();return b[p[0]++]&255;}
 static Node read(byte[] b,int[] p){int h=oct(b,p),t=h&31;if(t==31){t=0;int n=0,x;do{if(++n>4)throw new IllegalArgumentException();x=oct(b,p);t=(t<<7)|(x&127);}while((x&128)!=0);}int len=oct(b,p);if(len>=128){int n=len&127;if(n==0||n>3)throw new IllegalArgumentException();len=0;while(n-->0)len=(len<<8)|oct(b,p);}if(len>b.length-p[0])throw new IllegalArgumentException();byte[] v=Arrays.copyOfRange(b,p[0],p[0]+len);p[0]+=len;return new Node(t,h&192,v);}
 static Node one(byte[] b){int[] p={0};Node n=read(b,p);if(p[0]!=b.length)throw new IllegalArgumentException();return n;}
 static String level(int n){return n==0?"Software":n==1?"TEE":n==2?"StrongBox":"Desconhecido ("+n+")";}
 static String describe(X509Certificate cert,byte[] challenge){try{byte[] ext=cert.getExtensionValue("1.3.6.1.4.1.11129.2.1.17");if(ext==null)return "Extensão ausente.";Node outer=one(ext);if(outer.tag!=4||outer.cls!=0)throw new IllegalArgumentException();Node seq=one(outer.value);if(seq.tag!=16||seq.cls!=0)throw new IllegalArgumentException();Node[] a=seq.children();if(a.length!=8||a[0].tag!=2||a[1].tag!=10||a[2].tag!=2||a[3].tag!=10||a[4].tag!=4||a[5].tag!=4||a[6].tag!=16||a[7].tag!=16)throw new IllegalArgumentException();StringBuilder s=new StringBuilder("Versão da atestação: "+a[0].number()+"\nSegurança da atestação: "+level(a[1].number())+"\nSegurança da chave: "+level(a[3].number())+"\nDesafio local: "+(java.security.MessageDigest.isEqual(a[4].value,challenge)?"Coincide":"Divergente"));boolean found=false;for(Node n:a[7].children()){if(n.cls==128&&n.tag==704){if(found)throw new IllegalArgumentException();Node[] root=one(n.value).children();if(root.length<3||root.length>4||root[0].tag!=4||root[1].tag!=1||root[1].value.length!=1||root[2].tag!=10)throw new IllegalArgumentException();int state=root[2].number();String[] states={"Verified","SelfSigned","Unverified","Failed"};s.append("\nBloqueio declarado na atestação: ").append(root[1].value[0]!=0?"Bloqueado":"Desbloqueado").append("\nVerified Boot declarado: ").append(state>=0&&state<4?states[state]:"Desconhecido");found=true;}}if(!found)s.append("\nRoot of Trust: não informado na lista de hardware.");return s.toString();}catch(Exception e){return "Não foi possível interpretar a extensão de atestação.";}}
}
