package org.universal.playchecker;
public class AttestationReaderTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 static void rejects(byte[] b){try{AttestationReader.one(b);throw new AssertionError("Malformed DER accepted");}catch(IllegalArgumentException expected){}}
 public static void main(String[] args){
 check(AttestationReader.one(new byte[]{2,1,7}).number()==7);
 check(AttestationReader.one(new byte[]{(byte)0xbf,(byte)0x85,0x40,0}).tag==704);
 check(AttestationReader.one(new byte[]{48,3,2,1,1}).children().length==1);
 rejects(new byte[]{4,5,1}); rejects(new byte[]{4,(byte)128,0,0}); rejects(new byte[]{4,0,0}); rejects(new byte[]{(byte)0xbf});
 check(AttestationReader.level(1).equals("TEE"));check(AttestationReader.level(2).equals("StrongBox"));
 check(AttestationReader.patch(202611,false).equals("2026-11"));
 check(AttestationReader.patch(20261105,true).equals("2026-11-05"));
 check(AttestationReader.patch(202613,false).startsWith("Formato"));
 System.out.println("DER regression checks passed");
 }
}
