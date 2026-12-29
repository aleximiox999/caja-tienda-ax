package com.amphx.camera2;
import java.util.*;
class Check {
 static int n;
 static void test(String expected,String... labels){
  Supplier s=new Supplier(Arrays.asList(labels),Collections.singletonMap("issuer.123456789","NUEVA EMPRESA"));
  if(!expected.equals(s.name))throw new AssertionError(Arrays.toString(labels)+": "+s.name);
  n++;
 }
 public static void main(String[] args){
  test("PIL","PIL Andina S.A.","Sucursal 3","CLIENTE","COCA COLA");
  test("PIL","pil");
  test("COCA-COLA","EMBOL S.A.");
  test("COCA-COLA","Embotelladoras Bolivianas Unidas S.A.");
  test("COCA-COLA","COCA-COLA");
  test("NACHONAX","Nota de venta","Nachonax");
  test("HEBRÓN","HEBRON");
  test("DISTRIBUIDORA LA PAZ","Distribuidora La Paz");
  test("NUEVA EMPRESA","FACTURA","NIT: 123456789");
  test("","FACTURA","CLIENTE","NIT: 123456789");
  test("","PIL","NACHONAX");
  test("","FACTURA","CANTIDAD","COCA COLA");
  test("","PIL 500 ML");
  test("","FACTURA","NIT 123456789","NIT 123456780");
  test("");
  if(!Resolution.full(12000,9000)||!Resolution.full(9000,12000)||Resolution.full(4000,3000)||!Resolution.describe(3000,4000).endsWith("12 MP"))throw new AssertionError();
  int[] photo=new int[200*300];Arrays.fill(photo,0xff222222);
  for(int y=20;y<275;y++)for(int x=8;x<190;x++)photo[y*200+x]=0xffeeeeee;
  float[] corners=PaperEdges.find(photo,200,300,200,300);
  if(corners==null||Math.abs(corners[0]-8)>3||Math.abs(corners[5]-275)>3)throw new AssertionError();
  PaperLight light=new PaperLight(120,120);int[] pix=new int[120*12];
  Arrays.fill(pix,0xff888888);pix[0]=0xff080808;
  for(int y=0;y<120;y+=12)light.measureBlock(pix,y,12);
  light.prepare(false);light.apply(pix,0,12);
  if(pix[0]!=0xff080808||(pix[1]&255)<230)throw new AssertionError();
  System.out.println(n+" casos de proveedor y 4 de resolución correctos");
 }
}
