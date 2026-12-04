package com.aplexmovies.app;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.webkit.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    static final String API="https://api.themoviedb.org/3";
    static final String KEY="2e45f250dd9649f9c4ac88eb2f62a624";
    static final String IMG="https://image.tmdb.org/t/p/";
    static final int BG=0xff070a13, PANEL=0xff0e1422, PANEL2=0xff131c2e, LINE=0xff27334a,
            WHITE=0xfff5f7ff, MUTED=0xffa0aec5, RED=0xffff4777;
    LinearLayout root, body, grid, featuredDots;
    EditText search;
    String media="movie", query="", sort="popularity.desc", type="movie";
    String genre="", year="", language="";
    int page=1,totalPages=1,id,featuredIndex=0;
    boolean busy=false;
    ArrayList<JSONObject> items=new ArrayList<>(), featured=new ArrayList<>();
    Handler handler=new Handler(Looper.getMainLooper());
    Runnable carouselTask;

    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    GradientDrawable stroke(int color,int radius,int border){GradientDrawable d=shape(color,radius);d.setStroke(dp(1),border);return d;}
    TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(null,1);return v;}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    void space(LinearLayout parent,int h){View v=new View(this);parent.addView(v,lp(1,h));}
    TextView action(String label,Runnable run,boolean primary){TextView v=text(label,12,WHITE,true);v.setGravity(Gravity.CENTER);v.setPadding(dp(14),dp(10),dp(14),dp(10));v.setBackground(primary?shape(RED,10):stroke(PANEL2,10,LINE));v.setOnClickListener(w->run.run());return v;}

    @Override public void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);home();checkUpdate();}
    void base(){
        root=column();root.setBackgroundColor(BG);setContentView(root);
        TextView strip=text("●  APLEX CINEMA   /   DISCOVER SOMETHING WORTH WATCHING",9,0xffd4deef,true);
        strip.setLetterSpacing(.12f);strip.setPadding(dp(14),dp(8),dp(8),dp(8));strip.setBackgroundColor(0xff0b1120);root.addView(strip,lp(-1,32));
        LinearLayout header=row();header.setPadding(dp(16),dp(10),dp(16),dp(10));header.setBackgroundColor(BG);
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.ic_aplex);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);header.addView(logo,lp(38,38));
        LinearLayout brand=column();brand.setPadding(dp(10),0,0,0);
        TextView name=text("APLEX ",17,WHITE,true);name.append("MOVIES");brand.addView(name);
        TextView tagline=text("YOUR NEXT WATCH STARTS HERE",7,MUTED,true);tagline.setLetterSpacing(.13f);brand.addView(tagline);
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView home=text("HOME",10,WHITE,true);home.setPadding(dp(13),dp(9),dp(13),dp(9));home.setBackground(shape(PANEL2,9));home.setOnClickListener(v->home());header.addView(home);
        root.addView(header,lp(-1,-2));
        View line=new View(this);line.setBackgroundColor(LINE);root.addView(line,lp(-1,1));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=column();body.setPadding(dp(15),dp(18),dp(15),dp(30));scroll.addView(body);
    }
    void sectionTitle(String eyebrow,String heading){
        TextView e=text("—  "+eyebrow.toUpperCase(Locale.US),9,RED,true);e.setLetterSpacing(.15f);body.addView(e);
        TextView h=text(heading,25,WHITE,true);h.setLetterSpacing(-.04f);LinearLayout.LayoutParams p=lp(-1,-2);p.topMargin=dp(4);body.addView(h,p);
    }
    void home(){
        base();
        sectionTitle("POPULAR MOVIES",media.equals("tv")?"Popular TV shows.":"Popular movies.");
        space(body,12);
        buildFeatured();
        space(body,18);
        LinearLayout searchBox=row();searchBox.setPadding(dp(10),dp(5),dp(5),dp(5));searchBox.setBackground(stroke(PANEL,12,LINE));
        TextView icon=text("⌕",25,MUTED,false);icon.setPadding(dp(5),0,dp(8),0);searchBox.addView(icon);
        search=new EditText(this);search.setSingleLine(true);search.setTextColor(WHITE);search.setHintTextColor(MUTED);search.setTextSize(13);search.setHint("Search movies and TV shows...");search.setBackgroundColor(Color.TRANSPARENT);search.setPadding(0,0,0,0);search.setImeOptions(3);
        searchBox.addView(search,new LinearLayout.LayoutParams(0,dp(42),1));
        TextView go=action("Search ↗",()->applySearch(),true);searchBox.addView(go,lp(-2,40));body.addView(searchBox,lp(-1,-2));
        TextView hint=text("Press Enter to search. Use Filters to narrow results by genre, year or language.",9,MUTED,false);LinearLayout.LayoutParams hp=lp(-1,-2);hp.topMargin=dp(7);body.addView(hint,hp);
        space(body,28);
        sectionTitle("PICK YOUR NEXT WATCH",query.isEmpty()?(media.equals("tv")?"TV Shows.":"Popular movies."):"Search results.");
        space(body,12);
        LinearLayout controls=row();
        TextView movies=action("Movies",()->{media="movie";page=1;items.clear();query="";home();},media.equals("movie"));
        TextView tv=action("TV Shows",()->{media="tv";page=1;items.clear();query="";home();},media.equals("tv"));
        controls.addView(movies,new LinearLayout.LayoutParams(0,dp(38),1));
        LinearLayout.LayoutParams tvp=new LinearLayout.LayoutParams(0,dp(38),1);tvp.leftMargin=dp(7);controls.addView(tv,tvp);
        TextView filter=action("☷  Filters",()->filters(),false);LinearLayout.LayoutParams fp=lp(-2,38);fp.leftMargin=dp(7);controls.addView(filter,fp);
        body.addView(controls,lp(-1,-2));
        LinearLayout sortRow=row();TextView sortText=text("SORT  ·  "+sortLabel()+"  ▾",10,MUTED,true);sortText.setPadding(dp(3),dp(12),dp(10),dp(8));sortText.setOnClickListener(v->chooseSort());sortRow.addView(sortText);
        TextView count=text("Loading...",10,MUTED,false);sortRow.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));sortRow.addView(count);body.addView(sortRow,lp(-1,-2));
        grid=column();body.addView(grid,lp(-1,-2));
        TextView more=action("LOAD MORE TITLES",()->{if(page<totalPages){page++;loadCatalog(true);}},false);LinearLayout.LayoutParams mp=lp(-1,44);mp.topMargin=dp(15);body.addView(more,mp);
        TextView about=text("BUILT FOR MOVIE FANS\nOne library. Endless stories.\n\nExplore movies and TV series in one place. Open any title to view its synopsis, trailer, screenshots, cast members and available player options.",12,MUTED,false);about.setPadding(dp(16),dp(18),dp(16),dp(18));about.setBackground(stroke(PANEL,14,LINE));LinearLayout.LayoutParams ap=lp(-1,-2);ap.topMargin=dp(28);body.addView(about,ap);
        if(!query.isEmpty())search.setText(query);
        loadCatalog(false);
    }
    String sortLabel(){if(sort.equals("primary_release_date.desc"))return "NEWEST FIRST";if(sort.equals("vote_average.desc"))return "HIGHEST RATED";if(sort.equals("title.asc"))return "TITLE A–Z";return "MOST POPULAR";}
    void chooseSort(){String[] options={"Most popular","Newest first","Highest rated","Title A–Z"};new AlertDialog.Builder(this).setTitle("Sort titles").setItems(options,(d,n)->{sort=new String[]{"popularity.desc","primary_release_date.desc","vote_average.desc","title.asc"}[n];page=1;items.clear();home();}).show();}
    void buildFeatured(){
        FrameLayout frame=new FrameLayout(this);frame.setBackground(stroke(PANEL2,18,LINE));frame.setClipToOutline(true);
        ImageView bg=new ImageView(this);bg.setScaleType(ImageView.ScaleType.CENTER_CROP);bg.setBackgroundColor(PANEL2);frame.addView(bg,new FrameLayout.LayoutParams(-1,-1));
        View shade=new View(this);GradientDrawable grad=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xf0070a13,0xc0070a13,0x35070a13});shade.setBackground(grad);frame.addView(shade,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout info=column();info.setGravity(Gravity.BOTTOM);info.setPadding(dp(18),dp(20),dp(18),dp(20));
        TextView badge=text("●  POPULAR PICK     ★  —",9,WHITE,true);badge.setPadding(dp(9),dp(6),dp(9),dp(6));badge.setBackground(shape(0x88313b50,30));info.addView(badge,lp(-2,-2));
        TextView title=text("Discover something\nworth watching.",27,WHITE,true);title.setMaxLines(3);LinearLayout.LayoutParams tp=lp(-1,-2);tp.topMargin=dp(13);info.addView(title,tp);
        TextView meta=text("APLEX CINEMA  /  FEATURED MOVIE",9,0xffd1d8e6,true);meta.setLetterSpacing(.1f);LinearLayout.LayoutParams me=lp(-1,-2);me.topMargin=dp(8);info.addView(meta,me);
        TextView overview=text("Explore popular movies and TV shows, discover stories, cast and trailers.",11,0xffd4dced,false);overview.setMaxLines(3);LinearLayout.LayoutParams op=lp(-1,-2);op.topMargin=dp(8);info.addView(overview,op);
        TextView explore=action("Explore title  ↗",()->{if(!featured.isEmpty())open(featured.get(featuredIndex));},true);LinearLayout.LayoutParams ep=lp(-2,39);ep.topMargin=dp(13);info.addView(explore,ep);
        frame.addView(info,new FrameLayout.LayoutParams(-1,-1));
        TextView prev=text("‹",28,WHITE,true);prev.setGravity(Gravity.CENTER);prev.setBackground(shape(0x77313b50,30));FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(dp(35),dp(35),Gravity.RIGHT|Gravity.CENTER_VERTICAL);pp.rightMargin=dp(9);frame.addView(prev,pp);prev.setOnClickListener(v->showFeatured(-1,frame,bg,title,meta,overview,badge));
        TextView index=text("01 / 01",8,WHITE,true);index.setPadding(dp(9),dp(6),dp(9),dp(6));index.setBackground(shape(0x99313b50,30));FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT);ip.setMargins(0,dp(12),dp(12),0);frame.addView(index,ip);
        TextView next=text("›",28,WHITE,true);next.setGravity(Gravity.CENTER);next.setBackground(shape(0x77313b50,30));FrameLayout.LayoutParams np=new FrameLayout.LayoutParams(dp(35),dp(35),Gravity.RIGHT|Gravity.BOTTOM);np.rightMargin=dp(9);np.bottomMargin=dp(15);frame.addView(next,np);next.setOnClickListener(v->showFeatured(1,frame,bg,title,meta,overview,badge));
        LinearLayout.LayoutParams p=lp(-1,420);body.addView(frame,p);
        // Load featured catalogue independently of the main gallery.
        new Thread(()->{try{JSONObject data=get(API+"/trending/movie/week?api_key="+KEY+"&include_adult=false");JSONArray a=data.optJSONArray("results");ArrayList<JSONObject> found=new ArrayList<>();if(a!=null)for(int i=0;i<Math.min(10,a.length());i++)found.add(a.optJSONObject(i));runOnUiThread(()->{featured.clear();featured.addAll(found);if(!featured.isEmpty()){featuredIndex=0;showFeatured(0,frame,bg,title,meta,overview,badge);index.setText("01 / "+String.format(Locale.US,"%02d",featured.size()));carouselTask=()->{showFeatured(1,frame,bg,title,meta,overview,badge);handler.postDelayed(carouselTask,5500);};handler.postDelayed(carouselTask,5500);}});}catch(Exception ignored){} }).start();
    }
    void showFeatured(int step,FrameLayout frame,ImageView bg,TextView title,TextView meta,TextView overview,TextView badge){
        if(featured.isEmpty())return;featuredIndex=(featuredIndex+step+featured.size())%featured.size();JSONObject o=featured.get(featuredIndex);
        title.setText(o.optString("title",o.optString("name","Popular title")));
        meta.setText("APLEX CINEMA  /  "+(o.optString("release_date",o.optString("first_air_date","")).length()>=4?o.optString("release_date",o.optString("first_air_date","")).substring(0,4):"FEATURED")+"  /  FEATURE FILM");
        overview.setText(o.optString("overview","Discover the story, cast and trailer on APLEX Movies."));
        badge.setText("●  POPULAR PICK     ★  "+String.format(Locale.US,"%.1f",o.optDouble("vote_average")));
        String path=o.optString("backdrop_path",o.optString("poster_path",""));if(!path.isEmpty())loadImage(IMG+"w1280"+path,bg);
        TextView ix=(TextView)frame.findViewWithTag("featuredIndex");if(ix!=null)ix.setText(String.format(Locale.US,"%02d / %02d",featuredIndex+1,featured.size()));
    }
    void applySearch(){query=search.getText().toString().trim();page=1;items.clear();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);loadCatalog(false);}
    void filters(){
        LinearLayout box=column();EditText g=new EditText(this),y=new EditText(this),l=new EditText(this);
        g.setHint("Genre ID (e.g. 28 action, 35 comedy)");y.setHint("Release year (e.g. 2025)");l.setHint("Original language (e.g. en)");
        for(EditText e:new EditText[]{g,y,l}){e.setTextColor(WHITE);e.setHintTextColor(MUTED);box.addView(e);}
        new AlertDialog.Builder(this).setTitle("Filter titles").setView(box).setNegativeButton("Cancel",null).setNeutralButton("Reset",(d,n)->{genre="";year="";language="";page=1;items.clear();loadCatalog(false);}).setPositiveButton("Apply",(d,n)->{genre=g.getText().toString().trim();year=y.getText().toString().trim();language=l.getText().toString().trim();page=1;items.clear();loadCatalog(false);}).show();
    }
    void loadCatalog(boolean append){
        if(busy)return;busy=true;if(!append){grid.removeAllViews();TextView loading=text("Loading titles...",12,MUTED,false);loading.setPadding(0,dp(20),0,dp(20));grid.addView(loading);}
        String endpoint=query.isEmpty()?"/discover/"+media:"/search/"+media;
        String extra=query.isEmpty()?"&sort_by="+enc(sort):"&query="+enc(query);
        if(!genre.isEmpty())extra+="&with_genres="+enc(genre);
        if(!year.isEmpty())extra+=(media.equals("movie")?"&primary_release_year=":"&first_air_date_year=")+enc(year);
        if(!language.isEmpty())extra+="&with_original_language="+enc(language);
        final String url=API+endpoint+"?api_key="+KEY+"&include_adult=false&page="+page+extra;
        new Thread(()->{try{JSONObject data=get(url);JSONArray a=data.optJSONArray("results");ArrayList<JSONObject> results=new ArrayList<>();if(a!=null)for(int i=0;i<a.length();i++)results.add(a.optJSONObject(i));runOnUiThread(()->{busy=false;if(!append){items.clear();grid.removeAllViews();}items.addAll(results);totalPages=Math.max(1,data.optInt("total_pages",1));renderGrid();});}catch(Exception e){runOnUiThread(()->{busy=false;if(!append)grid.removeAllViews();TextView err=text("Could not load titles. Please check your connection.",12,0xffff8998,false);grid.addView(err);});}}).start();
    }
    void renderGrid(){
        grid.removeAllViews();if(items.isEmpty()){grid.addView(text("No titles found. Try another search or filters.",12,MUTED,false));return;}
        int columns=3;
        for(int i=0;i<items.size();i+=columns){LinearLayout line=row();line.setGravity(Gravity.TOP);for(int j=i;j<Math.min(i+columns,items.size());j++){JSONObject o=items.get(j);line.addView(movieCard(o),new LinearLayout.LayoutParams(0,-2,1));}for(int k=Math.min(columns,items.size()-i);k<columns;k++)line.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));LinearLayout.LayoutParams rp=lp(-1,-2);rp.bottomMargin=dp(17);grid.addView(line,rp);}
    }
    View movieCard(JSONObject o){
        LinearLayout card=column();card.setPadding(dp(4),dp(4),dp(4),dp(4));
        FrameLayout poster=new FrameLayout(this);poster.setBackground(shape(PANEL2,12));poster.setClipToOutline(true);
        ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);poster.addView(image,new FrameLayout.LayoutParams(-1,-1));
        String path=o.optString("poster_path","");if(!path.isEmpty())loadImage(IMG+"w500"+path,image);
        TextView fallback=text("APLEX",11,MUTED,true);fallback.setGravity(Gravity.CENTER);poster.addView(fallback,new FrameLayout.LayoutParams(-1,-1));if(!path.isEmpty())fallback.setVisibility(View.GONE);
        TextView rating=text("★ "+String.format(Locale.US,"%.1f",o.optDouble("vote_average")),9,WHITE,true);rating.setPadding(dp(6),dp(4),dp(6),dp(4));rating.setBackground(shape(0xdd0a1020,7));FrameLayout.LayoutParams r=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.LEFT);r.setMargins(dp(5),dp(5),0,0);poster.addView(rating,r);
        TextView kind=text(media.equals("tv")?"TV":"MOVIE",7,WHITE,true);kind.setPadding(dp(6),dp(4),dp(6),dp(4));kind.setBackground(shape(0xdd0a1020,7));FrameLayout.LayoutParams k=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.RIGHT);k.setMargins(0,0,dp(5),dp(5));poster.addView(kind,k);
        card.addView(poster,lp(-1,170));
        String date=o.optString("release_date",o.optString("first_air_date",""));String yr=date.length()>=4?date.substring(0,4):"—";
        TextView meta=text(yr+"  ·  "+(media.equals("tv")?"TV Series":"Movie"),8,MUTED,false);LinearLayout.LayoutParams mp=lp(-1,-2);mp.topMargin=dp(7);card.addView(meta,mp);
        TextView title=text(o.optString("title",o.optString("name","Untitled")),11,WHITE,true);title.setMaxLines(2);title.setMinHeight(dp(31));LinearLayout.LayoutParams tp=lp(-1,-2);tp.topMargin=dp(3);card.addView(title,tp);
        card.setOnClickListener(v->open(o));return card;
    }
    void open(JSONObject o){id=o.optInt("id");type=o.optString("media_type",media);if(!type.equals("tv")&&!type.equals("movie"))type=media;new Thread(()->{try{JSONObject d=get(API+"/"+type+"/"+id+"?api_key="+KEY+"&append_to_response=videos,credits,images,recommendations");runOnUiThread(()->details(d));}catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Unable to load details",Toast.LENGTH_SHORT).show());}}).start();}
    void details(JSONObject d){
        base();String title=d.optString("title",d.optString("name","Title"));String backdrop=d.optString("backdrop_path","");
        FrameLayout hero=new FrameLayout(this);hero.setBackground(shape(PANEL2,16));hero.setClipToOutline(true);ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);hero.addView(image,new FrameLayout.LayoutParams(-1,-1));if(!backdrop.isEmpty())loadImage(IMG+"w1280"+backdrop,image);
        View overlay=new View(this);overlay.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x22070a13,0xf0070a13}));hero.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout h=column();h.setGravity(Gravity.BOTTOM);h.setPadding(dp(16),dp(20),dp(16),dp(18));TextView back=text("‹  BACK TO LIBRARY",10,WHITE,true);back.setOnClickListener(v->home());h.addView(back);TextView name=text(title,27,WHITE,true);LinearLayout.LayoutParams np=lp(-1,-2);np.topMargin=dp(55);h.addView(name,np);TextView rating=text("★ "+String.format(Locale.US,"%.1f",d.optDouble("vote_average"))+"   ·   "+d.optString("release_date",d.optString("first_air_date","")),10,0xffe2e8f4,true);h.addView(rating);hero.addView(h,new FrameLayout.LayoutParams(-1,-1));body.addView(hero,lp(-1,300));
        space(body,15);TextView synopsis=text(d.optString("overview","Synopsis unavailable."),13,0xffd5dced,false);synopsis.setLineSpacing(dp(3),1f);body.addView(synopsis);
        JSONArray genres=d.optJSONArray("genres");if(genres!=null){LinearLayout tags=row();tags.setPadding(0,dp(12),0,dp(8));for(int i=0;i<Math.min(4,genres.length());i++){TextView tag=text(genres.optJSONObject(i).optString("name"),9,WHITE,true);tag.setPadding(dp(9),dp(6),dp(9),dp(6));tag.setBackground(shape(PANEL2,20));LinearLayout.LayoutParams p=lp(-2,-2);p.rightMargin=dp(6);tags.addView(tag,p);}body.addView(tags);}
        if(type.equals("movie")){TextView play=action("▶  PLAY MOVIE",()->play("movie/"+id),true);LinearLayout.LayoutParams p=lp(-1,48);p.topMargin=dp(12);body.addView(play,p);}else{TextView play=action("▶  PLAY EPISODE 1",()->play("tv/"+id+"/1/1"),true);LinearLayout.LayoutParams p=lp(-1,48);p.topMargin=dp(12);body.addView(play,p);}
        JSONObject videos=d.optJSONObject("videos");JSONArray va=videos==null?null:videos.optJSONArray("results");if(va!=null)for(int i=0;i<va.length();i++){JSONObject v=va.optJSONObject(i);if("Trailer".equalsIgnoreCase(v.optString("type"))&&"YouTube".equalsIgnoreCase(v.optString("site"))){String key=v.optString("key");TextView trailer=action("WATCH TRAILER",()->playUrl("https://www.youtube.com/embed/"+key),false);LinearLayout.LayoutParams p=lp(-1,44);p.topMargin=dp(8);body.addView(trailer,p);break;}}
        addDetailSection("CAST");JSONObject credits=d.optJSONObject("credits");JSONArray cast=credits==null?null:credits.optJSONArray("cast");if(cast!=null){for(int i=0;i<Math.min(12,cast.length());i++){JSONObject c=cast.optJSONObject(i);TextView person=text(c.optString("name")+"  ·  "+c.optString("character"),11,MUTED,false);person.setPadding(dp(4),dp(6),0,dp(6));body.addView(person);}}
        JSONObject rec=d.optJSONObject("recommendations");JSONArray results=rec==null?null:rec.optJSONArray("results");if(results!=null&&results.length()>0){addDetailSection("YOU MAY ALSO LIKE");for(int i=0;i<Math.min(5,results.length());i++){JSONObject r=results.optJSONObject(i);TextView item=action(r.optString("title",r.optString("name","More titles"))+"  ↗",()->open(r),false);LinearLayout.LayoutParams p=lp(-1,40);p.bottomMargin=dp(6);body.addView(item,p);}}
    }
    void addDetailSection(String s){space(body,22);TextView t=text("—  "+s,12,RED,true);t.setLetterSpacing(.12f);body.addView(t);}
    void play(String path){playUrl("https://embedmaster.link/"+path);}
    void playUrl(String url){
        Dialog dialog=new Dialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen);LinearLayout shell=column();shell.setBackgroundColor(Color.BLACK);LinearLayout bar=row();bar.setPadding(dp(14),dp(10),dp(14),dp(10));TextView close=text("✕  CLOSE PLAYER",12,WHITE,true);close.setOnClickListener(v->dialog.dismiss());bar.addView(close);shell.addView(bar);
        WebView web=new WebView(this);web.setBackgroundColor(Color.BLACK);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setMediaPlaybackRequiresUserGesture(false);web.setWebViewClient(new WebViewClient());web.setWebChromeClient(new WebChromeClient());shell.addView(web,new LinearLayout.LayoutParams(-1,0,1));dialog.setContentView(shell);dialog.show();web.loadUrl(url);
    }
    void loadImage(String url,ImageView target){new Thread(()->{try{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(12000);Bitmap b=BitmapFactory.decodeStream(c.getInputStream());c.disconnect();if(b!=null)runOnUiThread(()->target.setImageBitmap(b));}catch(Exception ignored){}}).start();}
    JSONObject get(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(15000);InputStream in=c.getInputStream();ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] q=new byte[8192];int n;while((n=in.read(q))>0)b.write(q,0,n);in.close();c.disconnect();return new JSONObject(b.toString("UTF-8"));}
    String enc(String s){try{return URLEncoder.encode(s,"UTF-8");}catch(Exception e){return s;}}
    void checkUpdate(){new Thread(()->{try{JSONObject r=get("https://api.github.com/repos/zipsara169-a11y/new-aplex-movie/releases/latest");JSONArray a=r.optJSONArray("assets");if(a!=null)for(int i=0;i<a.length();i++){JSONObject x=a.optJSONObject(i);if(x.optString("name").endsWith(".apk")){String u=x.optString("browser_download_url");runOnUiThread(()->new AlertDialog.Builder(this).setTitle("APLEX Movies update").setMessage("A new version is available. Download it now?").setNegativeButton("Later",null).setPositiveButton("Update now",(d,w)->download(u)).show());break;}}}catch(Exception ignored){}}).start();}
    void download(String u){try{DownloadManager.Request q=new DownloadManager.Request(Uri.parse(u));q.setTitle("APLEX Movies update");q.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);q.setDestinationInExternalFilesDir(this,Environment.DIRECTORY_DOWNLOADS,"aplex-update.apk");DownloadManager dm=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);long n=dm.enqueue(q);BroadcastReceiver br=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID,-1)!=n)return;Intent ins=new Intent(Intent.ACTION_INSTALL_PACKAGE);ins.setData(dm.getUriForDownloadedFile(n));ins.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(ins);unregisterReceiver(this);}};if(Build.VERSION.SDK_INT>=33)registerReceiver(br,new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),Context.RECEIVER_NOT_EXPORTED);else registerReceiver(br,new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));}catch(Exception e){Toast.makeText(this,"Update download failed",Toast.LENGTH_SHORT).show();}}
    @Override public void onBackPressed(){home();}
}