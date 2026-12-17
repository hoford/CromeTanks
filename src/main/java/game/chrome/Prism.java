package game.chrome;

/** Mirror positions in solution order on a 5x5 board. Light enters from the left. */
final class Prism {
 static final int[][] paths={{16,6},{5,20,23,8},{20,0,3,13,11,21},
  {10,0,4,24,21,16},{15,0,4,24,21,11,13,8}};
 static int initial(int level){
  int[] path=paths[level];
  int bits=0;
  for(int i=0;i<path.length;i++){
   int a=path[i],b=i==0?a-1:path[i-1],c=i+1==path.length?a+1:path[i+1];
   if((a-b)*(c-a)<0)bits|=1<<i;
  }
  int[] preset={0,2,17,10,82};
  return bits^preset[level];
 }
 static int index(int[] path,int cell){
  for(int i=0;i<path.length;i++)if(path[i]==cell)return i;
  return -1;
 }
 // Return the visited cells including an out-of-bounds endpoint via x/y pairs.
 static boolean trace(int level,int bits,int[] xy){
  int[] path=paths[level];
  int x=-1,y=path[0]/5,dx=1,dy=0,n=1;
  xy[1]=x;xy[2]=y;
  while(n<100){
   x+=dx;y+=dy;xy[++n*2-1]=x;xy[n*2]=y;xy[0]=n;
   if(x<0||x>=5||y<0||y>=5)return x==5&&y==path[path.length-1]/5;
   int i=index(path,y*5+x);
   if(i>=0){int sign=(bits&(1<<i))==0?-1:1;int next=dy*sign;dy=dx*sign;dx=next;}
  }
  return false;
 }
}
