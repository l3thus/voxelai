package tr.voxel.mobile;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.*;
import android.net.Uri;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.widget.FrameLayout;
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
import java.util.concurrent.*;
import org.json.*;

public final class Main extends Activity {
    private static final String HOME="https://appassets.androidplatform.net/ai/";
    private WebView web;
    private SharedPreferences prefs;
    private ValueCallback<Uri[]> picker;
    private File exporting;
    private Bridge bridge;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private ConnectivityManager network;
    private boolean resumed, pairedFolder, linkStarted;
    private final android.os.Handler ticks=new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable checkInbox=new Runnable(){
        @Override public void run(){
            if(!linkStarted||resumed||isDestroyed())return;
            if(!unmeteredWifi()){updateLink();return;}
            web.evaluateJavascript("window.voxelBackground?.()",null);
            ticks.postDelayed(this,60000);
        }
    };

    /** WebRTC bağlantısı etkinliğin WebView'ına aittir. Görev kapanınca hizmet de biter. */
    public static final class LinkService extends Service {
        @Override public android.os.IBinder onBind(Intent intent){return null;}
        @Override public int onStartCommand(Intent intent,int flags,int id){
            String channel="voxel_link";
            NotificationManager manager=getSystemService(NotificationManager.class);
            manager.createNotificationChannel(new NotificationChannel(channel,"Bilgisayar bağlantısı",NotificationManager.IMPORTANCE_LOW));
            PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notification notification=new Notification.Builder(this,channel)
                .setSmallIcon(android.R.drawable.stat_sys_download_done).setContentIntent(open)
                .setContentTitle("Voxel • Otomatik aktarım")
                .setContentText("Eşleşen bilgisayar kontrol ediliyor. Aktar menüsünden kapatabilirsin.")
                .setOngoing(true).setOnlyAlertOnce(true).build();
            startForeground(11,notification);
            return START_NOT_STICKY;
        }
    }
    private boolean unmeteredWifi(){
        if(network==null||network.isActiveNetworkMetered())return false;
        NetworkCapabilities caps=network.getNetworkCapabilities(network.getActiveNetwork());
        return caps!=null&&caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
    }
    private void updateLink(){
        boolean enabled=pairedFolder&&prefs.contains("folder")&&prefs.getBoolean("background",true)&&unmeteredWifi();
        if(!enabled||isDestroyed()){
            ticks.removeCallbacks(checkInbox);
            if(!resumed&&!isDestroyed())web.evaluateJavascript("window.voxelSleep?.()",null);
            if(linkStarted)stopService(new Intent(this,LinkService.class));
            linkStarted=false;
        }else if(resumed&&!linkStarted){
            try{
                startForegroundService(new Intent(this,LinkService.class));
                linkStarted=true;
            }catch(IllegalStateException|SecurityException e){
                notifyUser("Arka plan bağlantısı başlatılamadı. Voxel açıkken eşitleme sürecek.");
                return;
            }
            if(android.os.Build.VERSION.SDK_INT>=33&&!prefs.getBoolean("notificationAsked",false)
                    &&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                prefs.edit().putBoolean("notificationAsked",true).apply();
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},44);
            }
        }
    }
    @Override protected void onResume(){
        super.onResume();
        resumed=true;
        ticks.removeCallbacks(checkInbox);
        updateLink();
        web.evaluateJavascript("window.voxelResume?.();window.voxelForeground?.()",null);
    }
    @Override protected void onPause(){
        resumed=false;
        ticks.removeCallbacks(checkInbox);
        if(linkStarted&&unmeteredWifi())ticks.postDelayed(checkInbox,12000);
        else web.evaluateJavascript("window.voxelSleep?.()",null);
        super.onPause();
    }
    private final ConnectivityManager.NetworkCallback changes=new ConnectivityManager.NetworkCallback(){
        private Network last;
        @Override public void onAvailable(Network active){
            if(last!=null&&!active.equals(last))runOnUiThread(()->{
                if(!isDestroyed()){
                    updateLink();
                    web.evaluateJavascript("window.dispatchEvent(new Event('voxel-network'))",null);
                }
            });
            last=active;
        }
    };
    private final List<Uri> shared=new ArrayList<>();

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("voxel",MODE_PRIVATE);
        bridge=new Bridge();
        web=new WebView(this);
        FrameLayout frame=new FrameLayout(this);
        frame.addView(web,FrameLayout.LayoutParams.MATCH_PARENT,FrameLayout.LayoutParams.MATCH_PARENT);
        setContentView(frame);
        // Resize the actual WebView instead of padding its scrollable content.
        if(android.os.Build.VERSION.SDK_INT>=35)frame.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets i=insets.getInsets(android.view.WindowInsets.Type.systemBars()|
                    android.view.WindowInsets.Type.ime()|android.view.WindowInsets.Type.displayCutout());
            v.setPadding(i.left,i.top,i.right,i.bottom);
            return android.view.WindowInsets.CONSUMED;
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
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE,params.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE).setType("*/*"),42);
                return true;
            }
        });
        if(state==null){
            File[] partials=getCacheDir().listFiles((d,n)->n.startsWith("voxel")&&n.endsWith(".part"));
            if(partials!=null)for(File f:partials)f.delete();
        }
        web.loadUrl(HOME);
        network=getSystemService(ConnectivityManager.class);
        if(network!=null)network.registerDefaultNetworkCallback(changes);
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
    private void saveAs(File file,String leaf){
        if(isDestroyed()||exporting!=null){file.delete();return;}
        exporting=file;
        String mime=MimeTypeMap.getSingleton().getMimeTypeFromExtension(leaf.substring(leaf.lastIndexOf('.')+1).toLowerCase(Locale.ROOT));
        try{
            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(mime==null?"application/octet-stream":mime).putExtra(Intent.EXTRA_TITLE,leaf),43);
        }catch(ActivityNotFoundException ex){
            file.delete();exporting=null;notifyUser("Kaydetme ekranı açılamadı.");
        }
    }
    private void importShares(){
        ArrayList<Uri> batch=new ArrayList<>(shared);
        shared.clear();
        io.execute(()->{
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
        });
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==43&&exporting!=null){
            File file=exporting;exporting=null;
            Uri target=result==RESULT_OK&&data!=null?data.getData():null;
            io.execute(()->{
                try{
                    if(target==null){notifyUser("Kaydetme iptal edildi.");return;}
                    try(InputStream in=new FileInputStream(file);
                        OutputStream out=Objects.requireNonNull(getContentResolver().openOutputStream(target,"w"))){
                        byte[] buf=new byte[65536];int n;
                        while((n=in.read(buf))!=-1)out.write(buf,0,n);
                    }
                    notifyUser("Dosya kaydedildi.");
                }catch(Exception ex){notifyUser("Dosya kaydedilemedi. Depolama alanını kontrol et.");}
                finally{file.delete();}
            });
            return;
        }
        if(req==42&&picker!=null){
            Uri[] selected=null;
            if(result==RESULT_OK&&data!=null){
                ClipData clips=data.getClipData();
                if(clips!=null){
                    selected=new Uri[clips.getItemCount()];
                    for(int i=0;i<selected.length;i++)selected[i]=clips.getItemAt(i).getUri();
                }else if(data.getData()!=null)selected=new Uri[]{data.getData()};
            }
            picker.onReceiveValue(selected);
            picker=null;return;
        }
        if(req==41&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            Uri tree=data.getData();
            try{
                getContentResolver().takePersistableUriPermission(tree,data.getFlags()&3);
                if(!tree.toString().equals(prefs.getString("folder","")))
                    prefs.edit().putString("folder",tree.toString()).putString("folderId",UUID.randomUUID().toString()).apply();
                importShares();
                web.evaluateJavascript("if(window.syncNow)window.syncNow()",null);
                notifyUser("Eşitleme klasörü seçildi.");
            }catch(Exception ex){notifyUser("Klasör izni alınamadı.");}
        }
    }
    @Override protected void onDestroy(){
        pairedFolder=false;
        updateLink();
        if(network!=null)network.unregisterNetworkCallback(changes);
        io.execute(bridge::cleanup);
        io.shutdown();
        web.removeJavascriptInterface("VoxelAndroid");
        web.destroy();super.onDestroy();
    }
    private final class Bridge {
        @JavascriptInterface public void connected(){
            runOnUiThread(()->{if(!isDestroyed()&&!pairedFolder){pairedFolder=true;updateLink();}});
        }
        @JavascriptInterface public void disconnected(){
            runOnUiThread(()->{pairedFolder=false;updateLink();});
        }
        @JavascriptInterface public boolean backgroundEnabled(){return prefs.getBoolean("background",true);}
        @JavascriptInterface public boolean autoSyncAllowed(){return unmeteredWifi();}
        @JavascriptInterface public void setBackground(boolean enabled){
            prefs.edit().putBoolean("background",enabled).apply();
            runOnUiThread(Main.this::updateLink);
        }
        @JavascriptInterface public String transport(){
            NetworkCapabilities caps=network==null?null:network.getNetworkCapabilities(network.getActiveNetwork());
            if(caps==null)return "";
            if(caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))return "wifi";
            if(caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))return "cellular";
            return "";
        }
        final ContentResolver cr=getContentResolver();
        final Map<String,Uri> files=new HashMap<>(),dirs=new HashMap<>();
        final Map<String,String[]> hashes=new HashMap<>();
        Uri tree;
        File tmp;
        String receiving,receivingHash;
        long receivingSize;
        boolean manual;
        InputStream current;
        String reading;
        long pos;
        void cleanup(){
            if(tmp!=null)tmp.delete();
            tmp=null;receiving=null;
            if(current!=null)try{current.close();}catch(IOException ignored){}
            current=null;reading=null;
        }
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
            Uri selected=Uri.parse(prefs.getString("folder",""));
            if(!selected.equals(tree)){
                cleanup();
                hashes.clear();
                tree=selected;
            }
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
        // Keep file access and hashing off WebView's JavaScript thread.
        @JavascriptInterface public void request(int id,String raw){
            io.execute(()->{
                String result=call(raw);
                runOnUiThread(()->{
                    if(!isDestroyed())web.evaluateJavascript("window.voxelReply?.("+id+","+JSONObject.quote(result)+")",null);
                });
            });
        }
        private synchronized String call(String raw){
            JSONObject res=new JSONObject();
            try{
                JSONObject q=new JSONObject(raw);
                String op=q.getString("op"),name=q.optString("name");
                if(op.equals("choose")){runOnUiThread(Main.this::choose);return "{}";}
                String folderId=prefs.getString("folderId","legacy");
                if(op.equals("status"))return res.put("ready",prefs.contains("folder")).put("folderId",folderId).toString();
                boolean save=q.optBoolean("saveAs");
                if(save){
                    if(!op.equals("start")&&!op.equals("part")&&!op.equals("finish"))throw new IOException("Geçersiz işlem.");
                    safe(name.substring(name.lastIndexOf('/')+1));
                }else{
                    if(!prefs.contains("folder"))throw new IOException("Bir klasör seç.");
                    if(!folderId.equals(q.getString("folderId")))throw new IOException("Klasör değişti.");
                    if(op.equals("index"))return res.put("items",index()).toString();
                    if(!Uri.parse(prefs.getString("folder","")).equals(tree))throw new IOException("Klasör değişti.");
                }
                if(op.equals("verify")){
                    Uri actual=Objects.requireNonNull(files.get(name));
                    String leaf=name.substring(name.lastIndexOf('/')+1);
                    try(Cursor c=cr.query(actual,new String[]{Document.COLUMN_DISPLAY_NAME,Document.COLUMN_SIZE},null,null,null)){
                        if(c==null||!c.moveToFirst()||!leaf.equals(c.getString(0))||c.isNull(1))
                            throw new IOException("Kaydedilen dosya doğrulanamadı.");
                        res.put("size",c.getLong(1));
                    }
                    // Hedef sağlayıcının kaydettiği veriyi oku. Eski dizin önbelleği yeterli değil.
                    res.put("hash",hash(cr.openInputStream(actual)));
                    if(!folderId.equals(prefs.getString("folderId","legacy")))throw new IOException("Klasör değişti.");
                    return res.toString();
                }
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
                    if(offset==0||current==null||!name.equals(reading)||offset!=pos){
                        if(current!=null)current.close();
                        current=cr.openInputStream(files.get(name));reading=name;pos=0;
                        while(pos<offset){
                            long skipped=current.skip(offset-pos);
                            if(skipped<=0){
                                if(current.read()<0)throw new EOFException("Dosya kısaldı.");
                                skipped=1;
                            }
                            pos+=skipped;
                        }
                    }
                    if(!name.equals(reading)||offset!=pos)throw new IOException("Geçersiz konum.");
                    byte[] bytes=new byte[393216];int n=0,k;
                    while(n<bytes.length&&(k=current.read(bytes,n,bytes.length-n))>0)n+=k;
                    pos+=n;
                    if(pos>=q.getLong("size")){current.close();current=null;}
                    return res.put("data",Base64.encodeToString(bytes,0,n,Base64.NO_WRAP)).toString();
                }
                if(op.equals("start")){
                    manual=save;
                    long size=q.getLong("size");
                    String hash=q.getString("hash");
                    if(tmp!=null&&tmp.exists()&&name.equals(receiving)&&hash.equals(receivingHash)
                            &&size==receivingSize&&tmp.length()<=size)return res.put("offset",tmp.length()).toString();
                    if(tmp!=null)tmp.delete();
                    tmp=File.createTempFile("voxel",".part",getCacheDir());receiving=name;
                    receivingHash=hash;receivingSize=size;
                    res.put("offset",0);
                }else if(op.equals("part")&&manual==save&&name.equals(receiving)&&tmp.length()==q.getLong("offset")){
                    try(FileOutputStream out=new FileOutputStream(tmp,true)){
                        out.write(Base64.decode(q.getString("data"),Base64.DEFAULT));
                    }
                }else if(op.equals("finish")&&manual==save&&name.equals(receiving)){
                    if(tmp.length()!=receivingSize||!hash(new FileInputStream(tmp)).equals(q.getString("hash"))){
                        cleanup();throw new IOException("Aktarım eksik.");
                    }
                    if(save){
                        File file=tmp;
                        runOnUiThread(()->saveAs(file,name.substring(name.lastIndexOf('/')+1)));
                    }else{
                        try(InputStream in=new FileInputStream(tmp)){write(name,in,q.optString("base"));}
                        tmp.delete();
                    }
                    tmp=null;receiving=null;
                }else throw new IOException("Aktarım sırası hatalı.");
            }catch(Exception ex){
                try{res.put("error",ex.getMessage()==null?"Klasör iznini kontrol et.":ex.getMessage());}catch(Exception ignored){}
            }
            return res.toString();
        }
    }
}
