import java.util.*;
import fr.synxio.player.playback.pulse.*;
class ProbeSignature {
 public static void main(String[] args) {
    var a = new AudioAnalyser(48000, 1024);
    var samples = new float[1024];
    var random = new Random(76);
    var times = new long[10000];
    double check = 0;
    for (int j=-3000; j<times.length; j++){
      for(int k=0;k<samples.length;k++) samples[k]=(random.nextFloat()-0.5f)*0.25f;
      long t=System.nanoTime();
      var result=a.analyse(samples);
      for (int i=0;i<16;i++) check+=fr.synxio.design.Pulse.INSTANCE.peak(result.getBands(),i,16); long elapsed=System.nanoTime()-t;
      if(j>=0)times[j]=elapsed;
      if(result.getBands().length!=32)throw new AssertionError();
      for(float f:result.getBands()){ if(!(f>=0 && f<=1))throw new AssertionError(); check+=f; }
    }
    Arrays.sort(times);
    System.out.printf(Locale.ROOT,"p50 %.3f us, p95 %.3f us, p99 %.3f us, checksum %.4f%n", times[5000]/1000.,times[9500]/1000.,times[9900]/1000.,check);
 }
}
