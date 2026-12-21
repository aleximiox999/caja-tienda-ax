package com.amphx.pendientes;
import android.content.Context;
import android.os.Parcel;
import android.widget.RemoteViews;
import org.json.JSONArray;

/** Inline text-only collections avoid launcher-side adapter binding on regular lists. */
final class WidgetCollection {
 private static final int MAX_PARCEL_BYTES=320*1024;
 private static final int MAX_INLINE_ROWS=100;
 static RemoteViews.RemoteCollectionItems build(Context c,int k,boolean grid,String owner,JSONArray rows){
  if(rows.length()>MAX_INLINE_ROWS)return null;
  RemoteViews.RemoteCollectionItems.Builder builder=new RemoteViews.RemoteCollectionItems.Builder()
    .setHasStableIds(false).setViewTypeCount(2);
  RowsService.Rows tasks=k==PendingWidget.NOTES?null:new RowsService.Rows(c,k,grid);
  NoteRowsService.Rows notes=k==PendingWidget.NOTES?new NoteRowsService.Rows(c,grid):null;
  if(tasks!=null){tasks.owner=owner;tasks.rows=rows;}
  if(notes!=null){notes.owner=owner;notes.rows=rows;}
  int bytes=0;
  for(int pos=0;pos<rows.length();pos++){
   RemoteViews row=tasks!=null?tasks.getViewAt(pos):notes.getViewAt(pos);
   if(row==null)continue;
   Parcel parcel=Parcel.obtain();
   try{row.writeToParcel(parcel,0);bytes+=parcel.dataSize()+128;}
   finally{parcel.recycle();}
   if(bytes>MAX_PARCEL_BYTES)return null;
   builder.addItem(pos,row);
  }
  return builder.build();
 }
}
