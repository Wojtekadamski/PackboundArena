package pl.packbound.arena;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** Non-exported, grant-only, read-only provider for exactly one private verified APK. */
public final class UpdateApkProvider extends ContentProvider {
    @Override public boolean onCreate(){return true;}
    private File file(Uri uri)throws FileNotFoundException{
        Context c=getContext();if(c==null||!ApkUpdate.uri(c).equals(uri))throw new FileNotFoundException("Invalid URI");
        File f=ApkUpdate.finalFile(c);if(!f.isFile()||f.length()!=ApkUpdate.prefs(c).getLong("size",-1))throw new FileNotFoundException("APK not ready");return f;
    }
    @Override public String getType(Uri uri){return ApkUpdate.MIME;}
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException("Read only");
        return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
        File f;try{f=file(uri);}catch(FileNotFoundException ex){return null;}
        String[] cols=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;
        MatrixCursor cursor=new MatrixCursor(cols);Object[] row=new Object[cols.length];
        for(int i=0;i<cols.length;i++){if(OpenableColumns.DISPLAY_NAME.equals(cols[i]))row[i]=ApkUpdate.APK;else if(OpenableColumns.SIZE.equals(cols[i]))row[i]=f.length();}
        cursor.addRow(row);return cursor;
    }
    @Override public Uri insert(Uri uri,ContentValues value){throw new UnsupportedOperationException("Read only");}
    @Override public int update(Uri uri,ContentValues values,String selection,String[] args){throw new UnsupportedOperationException("Read only");}
    @Override public int delete(Uri uri,String selection,String[] args){throw new UnsupportedOperationException("Read only");}
}
