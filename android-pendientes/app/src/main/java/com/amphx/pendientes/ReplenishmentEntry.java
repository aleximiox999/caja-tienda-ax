package com.amphx.pendientes;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Combines product and count without confusing the product's size with a spoken count. */
final class ReplenishmentEntry {
 final String product;
 final int quantity;
 private ReplenishmentEntry(String p,int q){
  if(p.isEmpty())throw new IllegalArgumentException("ESCRIBE EL PRODUCTO");
  if(p.length()>240)throw new IllegalArgumentException("NOMBRE DEMASIADO LARGO");
  if(q<1||q>100000)throw new IllegalArgumentException("CANTIDAD INVÁLIDA (1 A 100000)");
  product=p;quantity=q;
 }
 private static final Pattern BARE=Pattern.compile("^(.+?)\\s+(\\d+)$");
 private static final Pattern DIGITS=Pattern.compile("[0-9]+");
 private static String tidy(String s){return s.trim().replaceAll("[\\s,;:.]+$","").trim();}
 static ReplenishmentEntry parse(String raw,boolean allowBare){
  String s=raw==null?"":raw.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+"," ");
  s=tidy(s);
  if(s.matches(".*\\s+(?:X|POR|CANTIDAD|EQUIS)$")||s.endsWith("×"))throw new IllegalArgumentException("INDICA LA CANTIDAD");
  // Choose the last valid separator, so e.g. PROMO 2 POR 1 X 4 is not truncated at POR.
  Matcher marker=Pattern.compile("(?i)(?:\\s+(?:POR|CANTIDAD|X|EQUIS)\\s+|\\s*×\\s*|\\s+X(?=\\d))").matcher(s);
  int lastStart=-1,lastEnd=-1;while(marker.find()){lastStart=marker.start();lastEnd=marker.end();}
  if(lastStart>0){
   String tail=tidy(s.substring(lastEnd)).replaceFirst("\\s+(?:UNIDAD(?:ES)?|PIEZAS?)$","");
   Integer n=number(tail);
   if(n!=null)return new ReplenishmentEntry(tidy(s.substring(0,lastStart)),n);
   // Explicit X / CANTIDAD with a numeric-looking malformed quantity should not save a mistaken count.
   String sep=s.substring(lastStart,lastEnd).trim();
   if(sep.equals("X")||sep.equals("×")||sep.equals("CANTIDAD")||sep.equals("EQUIS"))throw new IllegalArgumentException("ESCRIBE UNA CANTIDAD VÁLIDA");
  }
  if(allowBare){Matcher m=BARE.matcher(s);if(m.matches()){Integer n=number(m.group(2));return new ReplenishmentEntry(tidy(m.group(1)),n==null?0:n);}}
  return new ReplenishmentEntry(s,1);
 }
 private static final String[] SMALL={"CERO","UNO","DOS","TRES","CUATRO","CINCO","SEIS","SIETE","OCHO","NUEVE","DIEZ","ONCE","DOCE","TRECE","CATORCE","QUINCE","DIECISEIS","DIECISIETE","DIECIOCHO","DIECINUEVE","VEINTE","VEINTIUNO","VEINTIDOS","VEINTITRES","VEINTICUATRO","VEINTICINCO","VEINTISEIS","VEINTISIETE","VEINTIOCHO","VEINTINUEVE"};
 private static final String[] TENS={"","","","TREINTA","CUARENTA","CINCUENTA","SESENTA","SETENTA","OCHENTA","NOVENTA"};
 private static final String[] HUNDREDS={"","CIENTO","DOSCIENTOS","TRESCIENTOS","CUATROCIENTOS","QUINIENTOS","SEISCIENTOS","SETECIENTOS","OCHOCIENTOS","NOVECIENTOS"};
 static Integer number(String raw){
  String s=Normalizer.normalize(raw.trim().toUpperCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}+","").replaceAll("\\s+"," ");
  if(DIGITS.matcher(s).matches()){try{return Integer.parseInt(s);}catch(NumberFormatException e){return 0;}}
  if(s.equals("UN")||s.equals("UNA"))return 1;
  if(s.equals("VEINTIUN")||s.equals("VEINTIUNA"))return 21;
  if(s.equals("CIEN"))return 100;
  if(s.equals("MIL"))return 1000;
  int mil=s.indexOf(" MIL");
  if(mil>=0){Integer left=number(s.substring(0,mil));String rest=s.substring(mil+4).trim();Integer right=rest.isEmpty()?0:number(rest);if(left==null||right==null||left>100||right>=1000)return null;return left*1000+right;}
  if(s.startsWith("MIL ")){Integer right=number(s.substring(4));return right!=null&&right<1000?1000+right:null;}
  for(int i=0;i<SMALL.length;i++)if(SMALL[i].equals(s))return i;
  for(int i=3;i<TENS.length;i++){String t=TENS[i];if(s.equals(t))return i*10;if(s.startsWith(t+" Y ")){Integer n=number(s.substring(t.length()+3));return n!=null&&n>0&&n<10?i*10+n:null;}}
  for(int i=1;i<HUNDREDS.length;i++){String h=HUNDREDS[i];if(s.equals(h))return i*100;if(s.startsWith(h+" ")){Integer n=number(s.substring(h.length()+1));return n!=null&&n>0&&n<100?i*100+n:null;}}
  return null;
 }
}
