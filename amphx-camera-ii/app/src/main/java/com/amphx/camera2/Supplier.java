package com.amphx.camera2;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.*;

final class Supplier {
    static String norm(String value) {
        return Normalizer.normalize(value.toUpperCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replaceAll("[^A-Z0-9]+", " ").trim();
    }
    static final String[] RULES = {
        "PIL", "PIL ANDINA|PILANDINA|PIL",
        "COCA-COLA", "EMBOL|EMBOTELLADORAS? BOLIVIANAS? UNIDAS?|COCA ?COLA",
        "HEBRÓN", "HEBRON",
        "NACHONAX", "NACHO ?NAX"
    };
    static final Pattern TAX = Pattern.compile("\\bN ?I ?T (?:DEL EMISOR |EMISOR )?([0-9]{6,15})\\b");
    static final Pattern STOP = Pattern.compile("^(?:CLIENTE|SENOR|SENORES|COMPRADOR|NOMBRE DEL CLIENTE|NIT CI|CI NIT|DETALLE|CODIGO|CANTIDAD|PRODUCTO|DESCRIPCION|TOTAL|SUBTOTAL|CANT |ITEM |VENDIDO A|NOMBRE RAZON SOCIAL|DESTINATARIO)\\b");
    static final Pattern COMPANY = Pattern.compile("^(?:DISTRIBUIDORA|DISTRIBUCIONES|IMPORTADORA|COMERCIALIZADORA|INDUSTRIAS|EMBOTELLADORA) .{3,}|.{3,} (?:S A|S R L|SRL|LTDA|S A C|S A S)$");
    String nit="", name="", source="";
    Supplier(List<String> lines, Map<String,?> learned) {
        Set<String> brands=new LinkedHashSet<>(), legal=new LinkedHashSet<>(), ids=new HashSet<>();
        int line=0;
        for(String raw:lines) {
            String s=norm(raw);
            if(s.isEmpty())continue;
            if(++line>14||STOP.matcher(s).find())break;
            if(s.matches(".*\\b(CLIENTE|COMPRADOR|CANTIDAD|DESCRIPCION|CANT|PRECIO UNITARIO)\\b.*"))break;
            Matcher m=TAX.matcher(s);
            if(m.find())ids.add(m.group(1));
            if(line>9||s.length()>88||s.matches(".*\\b(BS|ML|KG|LITROS|UNIDADES|UNID|PACK|UN|PZA|CI)\\b.*"))continue;
            for(int i=0;i<RULES.length;i+=2)
                if(s.matches(".*\\b("+RULES[i+1]+")\\b.*"))brands.add(RULES[i]);
            if(COMPANY.matcher(s).matches()&&!s.matches(".*[0-9].*"))legal.add(raw.trim().toUpperCase(Locale.ROOT));
        }
        if(ids.size()==1)nit=ids.iterator().next();
        Object saved=nit.isEmpty()?null:learned.get("issuer."+nit);
        if(saved instanceof String){name=(String)saved;source="NIT GUARDADO";}
        else if(brands.size()==1){name=brands.iterator().next();source="ENCABEZADO";}
        else if(brands.isEmpty()&&legal.size()==1){name=legal.iterator().next();source="RAZÓN SOCIAL";}
    }
}
