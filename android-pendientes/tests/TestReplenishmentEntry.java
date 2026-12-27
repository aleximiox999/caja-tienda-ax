package com.amphx.pendientes;
public class TestReplenishmentEntry {
 static void check(String raw,boolean typed,String p,int n){ReplenishmentEntry r=ReplenishmentEntry.parse(raw,typed);if(!p.equals(r.product)||n!=r.quantity)throw new AssertionError(raw+" -> "+r.product+" × "+r.quantity);}
 static void invalid(String raw){try{ReplenishmentEntry.parse(raw,true);throw new AssertionError(raw);}catch(IllegalArgumentException expected){}}
 public static void main(String[] args){
  check("coca-cola 2 LT 3",true,"COCA-COLA 2 LT",3);
  check("Coca-Cola dos litros por cuatro",false,"COCA-COLA DOS LITROS",4);
  check("Coca-Cola 2 litros, por 4",false,"COCA-COLA 2 LITROS",4);
  check("Coca-Cola 2 LT X 4",true,"COCA-COLA 2 LT",4);
  check("Coca-Cola 2 LT x4",true,"COCA-COLA 2 LT",4);
  check("Coca-Cola 2 LT × 4",true,"COCA-COLA 2 LT",4);
  check("Coca-Cola 2 LT",true,"COCA-COLA 2 LT",1);
  check("Coca-Cola 2",false,"COCA-COLA 2",1);
  check("Coca-Cola 2 litros cantidad tres",false,"COCA-COLA 2 LITROS",3);
  check("agua por veintitrés",false,"AGUA",23);
  check("agua por treinta y dos unidades",false,"AGUA",32);
  check("PROMO 2 POR 1 X 4",true,"PROMO 2 POR 1",4);
  check("Cerveza 2.5 LT 12",true,"CERVEZA 2.5 LT",12);
  check("7 UP",true,"7 UP",1);
  check("agua por una unidad",false,"AGUA",1);
  check("agua equis cuatro",false,"AGUA",4);
  invalid("AGUA X");invalid("AGUA POR");invalid("AGUA X 0");invalid("AGUA X 100001");invalid("AGUA X DOSCIENTOS MIL");invalid("");
  System.out.println("REPOSICIÓN: typing, dictation, separators, default, quantity validation: OK");
 }
}
