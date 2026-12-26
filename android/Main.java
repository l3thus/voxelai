package tr.voxel.mobile;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.database.Cursor;
import android.util.Base64;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;

public final class Main extends Activity {
    private static final String HOME="https://appassets.androidplatform.net/ai/";
    private WebView web;
    private SharedPreferences prefs;
    private ValueCallback<Uri[]> picker;
    private Bridge bridge;
    private final List<Uri> shared=new ArrayList<>();

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("voxel",MODE_PRIVATE);
        bridge=new Bridge();
        web=new WebView(this);
        setContentView(web);
        if(android.os.Build.VERSION.SDK_INT>=35)web.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets i=insets.getInsets(android.view.WindowInsets.Type.systemBars()|
                    android.view.WindowInsets.Type.ime()|android.view.WindowInsets.Type.displayCutout());
            v.setPadding(i.left,i.top,i.right,i.bottom);
            return insets;
        });
        WebSettings settings=web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.addJavascriptInterface(bridge,"VoxelAndroid");
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest req){
                return !req.getUrl().toString().equals(HOME);
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest req){
                Uri u=req.getUrl();
                if(u.toString().startsWith(HOME)){
                    String name=u.getPath().substring(4);
                    if(name.isEmpty())name="index.html";
                    if(name.matches("[a-zA-Z0-9_.-]+\\.(js|html|css|svg)")){
                        String type=name.endsWith(".js")?"text/javascript":name.endsWith(".svg")?"image/svg+xml":name.endsWith(".css")?"text/css":"text/html";
                        try{return new WebResourceResponse(type,"UTF-8",getAssets().open(name));}
                        catch(IOException ignored){}
                    }
                }
                if(!req.isForMainFrame() && "https".equals(u.getScheme()) && "0.peerjs.com".equals(u.getHost()))
                    return null;
                return new WebResourceResponse("text/plain","utf-8",new ByteArrayInputStream(new byte[0]));
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(picker!=null)picker.onReceiveValue(null);
                picker=cb;
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),42);
                return true;
            }
        });
        if(state==null){
            File[] partials=getCacheDir().listFiles((d,n)->n.startsWith("voxel")&&n.endsWith(".part"));
            if(partials!=null)for(File f:partials)f.delete();
        }
        web.loadUrl(HOME);
        receive(getIntent());
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);receive(i);}
    private void receive(Intent i){
        if(Intent.ACTION_SEND.equals(i.getAction())){
            Uri item=i.getParcelableExtra(Intent.EXTRA_STREAM);
            if(item!=null && "content".equals(item.getScheme()))shared.add(item);
            if(prefs.contains("folder"))importShares();else choose();
        }
    }
    private void choose(){
        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
          Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION|
          Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION),41);
    }
    private void notifyUser(String msg){runOnUiThread(()->Toast.makeText(this,msg,Toast.LENGTH_LONG).show());}
    private void importShares(){
        ArrayList<Uri> batch=new ArrayList<>(shared);
        shared.clear();
        new Thread(()->{
            for(Uri u:batch)try{
                synchronized(bridge){
                    String name="Paylasim-"+System.currentTimeMillis();
                    try(Cursor c=getContentResolver().query(u,new String[]{"_display_name"},null,null,null)){
                        if(c!=null&&c.moveToFirst()&&!c.isNull(0))name=c.getString(0);
                    }
                    Bridge.safe(name);
                    bridge.index();
                    if(bridge.files.containsKey(name))name=System.currentTimeMillis()+"-"+name;
                    try(InputStream in=getContentResolver().openInputStream(u)){
                        bridge.write(name,in,"");
                    }
                }
                notifyUser("Eşitleme klasörüne eklendi.");
            }catch(Exception ex){notifyUser("Paylaşım alınamadı.");}
        }).start();
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==42&&picker!=null){
            picker.onReceiveValue(result==RESULT_OK&&data!=null&&data.getData()!=null?new Uri[]{data.getData()}:null);
            picker=null;return;
        }
        if(req==41&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            Uri tree=data.getData();
            try{
                getContentResolver().takePersistableUriPermission(tree,data.getFlags()&3);
                prefs.edit().putString("folder",tree.toString()).apply();
                importShares();
                web.evaluateJavascript("if(window.syncNow)window.syncNow()",null);
                notifyUser("Eşitleme klasörü seçildi.");
            }catch(Exception ex){notifyUser("Klasör izni alınamadı.");}
        }
    }
    @Override protected void onDestroy(){
        web.removeJavascriptInterface("VoxelAndroid");
        web.destroy();super.onDestroy();
    }
    private final class Bridge {
        final ContentResolver cr=getContentResolver();
        final Map<String,Uri> files=new HashMap<>(),dirs=new HashMap<>();
        final Map<String,String[]> hashes=new HashMap<>();
        Uri tree;
        File tmp;
        String receiving;
        InputStream current;
        String reading;
        long pos;
        static void safe(String name)throws IOException{
            if(name.isEmpty()||name.startsWith(".")||name.length()>200||name.matches(".*[\\\\/:*?\"<>|\\p{Cntrl}].*")||
                !name.trim().equals(name)||name.endsWith("."))throw new IOException("Geçersiz ad.");
        }
        String hash(InputStream in)throws Exception{
            try(InputStream s=in){
                MessageDigest md=MessageDigest.getInstance("SHA-256");
                byte[] buf=new byte[65536];int n;
                while((n=s.read(buf))!=-1)md.update(buf,0,n);
                StringBuilder b=new StringBuilder();
                for(byte v:md.digest())b.append(Integer.toHexString(256+(v&255)).substring(1));
                return b.toString();
            }
        }
        void walk(String prefix,Uri dir,JSONArray list,int depth)throws Exception{
            if(depth>23)throw new IOException("Klasör çok derin.");
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getDocumentId(dir));
            try(Cursor c=cr.query(children,new String[]{Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,
                    Document.COLUMN_MIME_TYPE,Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED},null,null,null)){
                if(c==null)throw new IOException("Klasör okunamadı.");
                while(c.moveToNext()){
                    String leaf=c.getString(1);
                    try{safe(leaf);}catch(IOException bad){continue;}
                    String name=prefix+leaf;
                    Uri u=DocumentsContract.buildDocumentUriUsingTree(tree,c.getString(0));
                    if(Document.MIME_TYPE_DIR.equals(c.getString(2))){
                        dirs.put(name,u);
                        walk(name+"/",u,list,depth+1);continue;
                    }
                    if(c.isNull(3)||c.getLong(3)>8589934592L)continue;
                    if(files.size()>=6000)throw new IOException("6000 dosya sınırı.");
                    files.put(name,u);
                    String stamp=u+":"+c.getLong(3)+":"+c.getLong(4);
                    String[] cached=hashes.get(name);
                    if(cached==null||!cached[0].equals(stamp)||c.getLong(4)==0){
                        cached=new String[]{stamp,hash(cr.openInputStream(u))};
                        hashes.put(name,cached);
                    }
                    list.put(new JSONObject().put("name",name).put("size",c.getLong(3)).put("hash",cached[1]));
                }
            }
        }
        JSONArray index()throws Exception{
            files.clear();dirs.clear();
            tree=Uri.parse(prefs.getString("folder",""));
            Uri root=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
            dirs.put("",root);
            JSONArray list=new JSONArray();
            walk("",root,list,0);
            return list;
        }
        void write(String path,InputStream in,String base)throws Exception{
            String[] parts=path.split("/",-1);
            for(String part:parts)safe(part);
            String prefix="";
            Uri parent=dirs.get("");
            for(int i=0;i<parts.length-1;i++){
                prefix+=(i==0?"":"/")+parts[i];
                if(!dirs.containsKey(prefix))dirs.put(prefix,Objects.requireNonNull(DocumentsContract.createDocument(cr,parent,Document.MIME_TYPE_DIR,parts[i])));
                parent=dirs.get(prefix);
            }
            Uri old=files.get(path);
            if(old!=null && !hash(cr.openInputStream(old)).equals(base))throw new IOException("Telefondaki dosya değişti.");
            if(old==null&&!base.isEmpty())throw new IOException("Dosya taşındı.");
            String leaf=parts[parts.length-1];
            Uri dest=Objects.requireNonNull(DocumentsContract.createDocument(cr,parent,"application/octet-stream",".voxel-"+UUID.randomUUID()));
            try(OutputStream out=cr.openOutputStream(dest,"w")){
                byte[] buf=new byte[65536];int n;
                while((n=in.read(buf))!=-1)out.write(buf,0,n);
            }
            Uri backup=null;
            if(old!=null)backup=Objects.requireNonNull(DocumentsContract.renameDocument(cr,old,".voxel-backup-"+UUID.randomUUID()));
            try{files.put(path,Objects.requireNonNull(DocumentsContract.renameDocument(cr,dest,leaf)));}
            catch(Exception e){if(backup!=null)DocumentsContract.renameDocument(cr,backup,leaf);throw e;}
            hashes.remove(path);
            if(backup!=null)DocumentsContract.deleteDocument(cr,backup);
        }
        @JavascriptInterface public synchronized String call(String raw){
            JSONObject res=new JSONObject();
            try{
                JSONObject q=new JSONObject(raw);
                String op=q.getString("op"),name=q.optString("name");
                if(op.equals("choose")){runOnUiThread(Main.this::choose);return "{}";}
                if(op.equals("status"))return res.put("ready",prefs.contains("folder")).toString();
                if(!prefs.contains("folder"))throw new IOException("Bir klasör seç.");
                if(op.equals("index"))return res.put("items",index()).toString();
                if(!Uri.parse(prefs.getString("folder","")).equals(tree))throw new IOException("Klasör değişti.");
                if(op.equals("rename")){
                    String next=q.getString("new");
                    String src=name.substring(0,name.lastIndexOf('/')+1);
                    String leaf=next.substring(next.lastIndexOf('/')+1);
                    safe(leaf);
                    Uri old=files.get(name);
                    if(!next.equals(src+leaf)||files.containsKey(next)||old==null||
                            !hash(cr.openInputStream(old)).equals(q.getString("hash")))throw new IOException("Dosya değişti.");
                    Uri changed=Objects.requireNonNull(DocumentsContract.renameDocument(cr,old,leaf));
                    files.remove(name);files.put(next,changed);hashes.remove(name);
                    return "{}";
                }
                if(op.equals("read")){
                    long offset=q.getLong("offset");
                    if(offset==0){
                        if(current!=null)current.close();
                        current=cr.openInputStream(files.get(name));reading=name;pos=0;
                    }
                    if(!name.equals(reading)||offset!=pos)throw new IOException("Geçersiz konum.");
                    byte[] bytes=new byte[393216];int n=0,k;
                    while(n<bytes.length&&(k=current.read(bytes,n,bytes.length-n))>0)n+=k;
                    pos+=n;
                    if(pos>=q.getLong("size")){current.close();current=null;}
                    return res.put("data",Base64.encodeToString(bytes,0,n,Base64.NO_WRAP)).toString();
                }
                if(op.equals("start")){
                    if(tmp!=null)tmp.delete();
                    tmp=File.createTempFile("voxel",".part",getCacheDir());receiving=name;
                }else if(op.equals("part")&&name.equals(receiving)&&tmp.length()==q.getLong("offset")){
                    try(FileOutputStream out=new FileOutputStream(tmp,true)){
                        out.write(Base64.decode(q.getString("data"),Base64.DEFAULT));
                    }
                }else if(op.equals("finish")&&name.equals(receiving)){
                    if(!hash(new FileInputStream(tmp)).equals(q.getString("hash")))throw new IOException("Aktarım eksik.");
                    try(InputStream in=new FileInputStream(tmp)){write(name,in,q.optString("base"));}
                    tmp.delete();tmp=null;receiving=null;
                }else throw new IOException("Aktarım sırası hatalı.");
            }catch(Exception ex){
                try{res.put("error",ex.getMessage()==null?"Klasör iznini kontrol et.":ex.getMessage());}catch(Exception ignored){}
            }
            return res.toString();
        }
    }
}
