package com.amphx.pendientes;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Plain-text prefixes survive sync. Edit prefixes only, so existing spans stay attached. */
final class NoteLists {
 static final String[] CHOICES={"1.  2.  3.     Números","○    Círculo vacío","●    Círculo lleno","▪    Cuadrado lleno","□    Cuadrado vacío","✓    Verificación","➜    Flecha","–    Guion","A.  B.  C.     Letras","I)  II)  III)     Romanos"};
 private static final String[] MARK={"","○","●","▪","□","✓","➜","–"};
 private static final Pattern PREFIX=Pattern.compile("^([1-9][0-9]{0,3}\\.|[A-Z]{1,3}\\.|[IVXLCDM]+\\)|[○●▪□✓➜–]) ");
 private static final String[] ROMAN={"M","CM","D","CD","C","XC","L","XL","X","IX","V","IV","I"};
 private static final int[] VALUES={1000,900,500,400,100,90,50,40,10,9,5,4,1};
 static String prefix(int type,int n){
  if(type<0)return "";
  if(type==0)return n+". ";
  if(type==8){
   String s="";
   while(n>0){n--;s=(char)('A'+n%26)+s;n/=26;}
   return s+". ";
  }
  if(type==9){
   StringBuilder s=new StringBuilder();
   for(int i=0;i<VALUES.length;i++)while(n>=VALUES[i]){s.append(ROMAN[i]);n-=VALUES[i];}
   return s+") ";
  }
  return MARK[type]+" ";
 }
 static final class Change {
  final int from,to; final String text;
  Change(int from,int to,String text){this.from=from;this.to=to;this.text=text;}
 }
 static ArrayList<Change> select(String s,int first,int last,int type){
  ArrayList<Change> edits=new ArrayList<>();
  int p=s.lastIndexOf('\n',first-1)+1,n=1;
  do{
   int end=s.indexOf('\n',p);if(end<0)end=s.length();
   Matcher m=PREFIX.matcher(s.substring(p,end));
   int to=m.find()?p+m.end():p;
   edits.add(new Change(p,to,prefix(type,n++)));
   p=end+1;
  }while(p<last);
  return edits;
 }
 // Called after a single Enter. A second Enter on an empty item exits the list.
 static Change enter(String s,int pos){
  int p=s.lastIndexOf('\n',pos-1)+1;
  String line=s.substring(p,pos);
  Matcher m=PREFIX.matcher(line);if(!m.find())return null;
  if(line.substring(m.end()).trim().isEmpty()&&(pos+1==s.length()||s.charAt(pos+1)=='\n'))
   return new Change(p,pos+1,"");
  String token=m.group(1),next=m.group();
  if(token.endsWith(".")){
   String raw=token.substring(0,token.length()-1);
   if(Character.isDigit(raw.charAt(0)))next=prefix(0,Integer.parseInt(raw)+1);
   else{
    int n=0;for(char ch:raw.toCharArray())n=n*26+ch-'A'+1;
    next=prefix(8,n+1);
   }
  }else if(token.endsWith(")")){
   int n=0,offset=0;
   for(int i=0;i<ROMAN.length;i++)while(token.startsWith(ROMAN[i],offset)){
    n+=VALUES[i];offset+=ROMAN[i].length();
   }
   if(n>3999||!prefix(9,n).equals(m.group()))return null;
   next=prefix(9,n+1);
  }
  return new Change(pos+1,pos+1,next);
 }
}
