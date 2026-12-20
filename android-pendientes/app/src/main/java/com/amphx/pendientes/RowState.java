package com.amphx.pendientes;

import java.time.*;
import java.time.format.DateTimeFormatter;

final class RowState {
 static final int ACTIVE=0, ARCHIVE=1, TRASH=2;
 static final ZoneId ZONE=ZoneId.of("America/La_Paz");
 static final String ARCHIVED="archivado_en", DELETED="papelera_en";
 static boolean present(String value){return value!=null&&!value.isEmpty()&&!"null".equals(value);}
 static int folder(String archive,String trash){return present(trash)?TRASH:present(archive)?ARCHIVE:ACTIVE;}
 static Instant expires(String stamp){return OffsetDateTime.parse(stamp).atZoneSameInstant(ZONE).plusMonths(1).toInstant();}
 static String deadline(String stamp){return expires(stamp).atZone(ZONE).format(DateTimeFormatter.ofPattern("dd-MM-yyyy · HH:mm"));}
 static int swipe(float dx,float width,float density,int from){
  if(width<=0||from==TRASH||Math.abs(dx)<Math.min(width*.65f,Math.max(86*density,width*.39f)))return -1;
  return dx>0?TRASH:from==ARCHIVE?ACTIVE:ARCHIVE;
 }
}
