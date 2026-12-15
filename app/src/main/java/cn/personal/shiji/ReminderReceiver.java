package cn.personal.shiji;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import org.json.*;
import java.util.Calendar;

public class ReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL="study_reminders", DAILY="cn.personal.shiji.DAILY", DUE="cn.personal.shiji.DUE";
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("shiji_private",Context.MODE_PRIVATE);}
    static void createChannel(Context c){NotificationManager nm=c.getSystemService(NotificationManager.class);if(nm!=null)nm.createNotificationChannel(new NotificationChannel(CHANNEL,"背诵复习提醒",NotificationManager.IMPORTANCE_DEFAULT));}
    static boolean allowed(Context c){NotificationManager nm=c.getSystemService(NotificationManager.class);return nm!=null&&nm.areNotificationsEnabled()&&(Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED);}
    static JSONObject state(Context c){try{return new JSONObject(prefs(c).getString("state","{}"));}catch(Exception ex){return new JSONObject();}}
    static PendingIntent alarmIntent(Context c,String action,int request){return PendingIntent.getBroadcast(c,request,new Intent(c,ReminderReceiver.class).setAction(action),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    static int dueCount(JSONObject s,long now){
        int n=0;JSONArray ms=s.optJSONArray("materials");if(ms==null)return 0;
        for(int i=0;i<ms.length();i++){JSONObject m=ms.optJSONObject(i);if(m==null)continue;JSONArray ps=m.optJSONArray("parts");if(ps==null)continue;for(int j=0;j<ps.length();j++){JSONObject p=ps.optJSONObject(j);if(p!=null&&p.optLong("due",Long.MAX_VALUE)<=now)n++;}}
        return n;
    }
    static long nextUnnotified(JSONObject s,long cutoff){
        long next=Long.MAX_VALUE;JSONArray ms=s.optJSONArray("materials");if(ms==null)return next;
        for(int i=0;i<ms.length();i++){JSONObject m=ms.optJSONObject(i);if(m==null)continue;JSONArray ps=m.optJSONArray("parts");if(ps==null)continue;for(int j=0;j<ps.length();j++){JSONObject p=ps.optJSONObject(j);if(p==null)continue;long d=p.optLong("due",Long.MAX_VALUE);if(d>cutoff&&d<next)next=d;}}
        return next;
    }
    static synchronized void schedule(Context c){
        AlarmManager am=c.getSystemService(AlarmManager.class);if(am==null)return;
        PendingIntent daily=alarmIntent(c,DAILY,1), due=alarmIntent(c,DUE,2);
        am.cancel(daily);am.cancel(due);
        if(!allowed(c))return;
        JSONObject s=state(c), settings=s.optJSONObject("settings");if(settings==null)return;
        long now=System.currentTimeMillis();
        if(settings.optBoolean("dailyEnabled",true)){
            String t=settings.optString("dailyTime","20:00");
            int h=20,m=0;try{String[] a=t.split(":");h=Integer.parseInt(a[0]);m=Integer.parseInt(a[1]);}catch(Exception ignored){}
            if(h<0||h>23||m<0||m>59){h=20;m=0;}
            Calendar next=Calendar.getInstance();next.set(Calendar.HOUR_OF_DAY,h);next.set(Calendar.MINUTE,m);next.set(Calendar.SECOND,0);next.set(Calendar.MILLISECOND,0);if(next.getTimeInMillis()<=now)next.add(Calendar.DAY_OF_YEAR,1);
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.getTimeInMillis(),daily);
        }
        if(settings.optBoolean("dueEnabled",true)){
            long cutoff=prefs(c).getLong("lastDueNotification",0L);
            long n=nextUnnotified(s,cutoff);
            if(n!=Long.MAX_VALUE)am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,Math.max(now+1000L,n),due);
        }
    }
    static void show(Context c,String title,String text,int id){
        if(!allowed(c))return;
        createChannel(c);
        PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setContentIntent(open).build();
        c.getSystemService(NotificationManager.class).notify(id,n);
    }
    static void test(Context c){if(allowed(c))show(c,"拾记 · 测试通知","提醒权限已开启，打开拾记查看背诵计划。",901);else android.widget.Toast.makeText(c,"系统通知已关闭，请在设置中允许通知。",android.widget.Toast.LENGTH_LONG).show();}
    @Override public void onReceive(Context c,Intent intent){
        String action=intent.getAction();long now=System.currentTimeMillis();
        if(allowed(c)&&DAILY.equals(action)){
            int n=dueCount(state(c),now);if(n>0)show(c,"拾记 · 每日复习","今天还有 "+n+" 个背诵单元需要复习。",101);
        }else if(allowed(c)&&DUE.equals(action)){
            JSONObject s=state(c);long cutoff=prefs(c).getLong("lastDueNotification",0L);
            if(nextUnnotified(s,cutoff)<=now){
                int n=dueCount(s,now);if(n>0)show(c,"拾记 · 复习时间到","有 "+n+" 个到期背诵单元，点击开始复习。",102);
                prefs(c).edit().putLong("lastDueNotification",now).apply();
            }
        }
        schedule(c);
    }
}
