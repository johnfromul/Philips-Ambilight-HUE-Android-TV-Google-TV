package local.tv.hue;

/** Single stream worker. Tolerate one brief burst of UDP loss after a confirmed Lounge wake. */
final class LoungeWake {
 private long wake=-1,first=-1;
 private int missed;
 void arm(long now){wake=now;first=-1;missed=0;}
 boolean drop(long now,boolean permissionError){
  if(!permissionError||wake<0||now<wake||now-wake>=10000)return false;
  if(first<0)first=now;
  if(now<first||now-first>=900||missed>=24)return false;
  missed++;
  return true;
 }
 int recovered(long now){
  if(first<0)return 0;
  int duration=(int)Math.max(1,now-first);
  wake=-1;first=-1;missed=0;
  return duration;
 }
}
