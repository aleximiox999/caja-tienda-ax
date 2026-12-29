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
  System.out.println(n+" casos de proveedor y 4 de resolución correctos");
 }
}
