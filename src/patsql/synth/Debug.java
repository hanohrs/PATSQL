package patsql.synth;

import patsql.ra.operator.RA;
import patsql.synth.filler.FillingConstraint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public class Debug {

	public static boolean isDebugMode = true;
	private static final ThreadLocal<Time> threadLocalTime =
			ThreadLocal.withInitial(() -> new Time(new HashMap<>(), new ArrayList<>()));

	public static void printSummary() {
		if (isDebugMode) {
			print();
		}
	}

	public static void doneSynth(Long ms) {
		final Time time = threadLocalTime.get();
		time.synthms.add(ms);
	}

	public static void register(RA r, FillingConstraint c, Long ms) {
		final Time time = threadLocalTime.get();
		final RaC rac = new RaC(r, c);
		time.ra2ms.merge(rac, ms, Long::sum);
	}

	public static void print() {
		final Time time = threadLocalTime.get();
		System.out.println("** DEBUG INFO **");
		System.out.println(new Date());
		time.ra2ms.entrySet().stream()
				.sorted(Entry.comparingByValue())
				.forEach(entry -> {
					String str = String.format("%10d ms", entry.getValue());
					System.out.println(str + " " + entry.getKey());
				});

		final List<Long> synthms = time.synthms;
		if (!synthms.isEmpty()) {
			System.out.println(" - for each program");

			Collections.sort(synthms);
			Long max = synthms.get(synthms.size() - 1);
			Long min = synthms.get(0);
			Long med = synthms.get((synthms.size() - 1) / 2);
			long sum = synthms.stream().mapToLong(l -> l).sum();
			int size = synthms.size();
			long avg = sum / size;

			System.out.println("  size " + String.format("%10d", size));
			System.out.println("   min " + String.format("%10d ms", min));
			System.out.println("   med " + String.format("%10d ms", med));
			System.out.println("   avg " + String.format("%10d ms", avg));
			System.out.println("   max " + String.format("%10d ms", max));
			System.out.println("   sum " + String.format("%10d ms", sum));

			for (Long t : synthms) {
				System.out.println((t != 0) ? t : 1);

//					double r = ((double) t / (double) max) * 60;
//					System.out.print("|");
//					for (int i = 0; i < (int) r; i++) {
//						System.out.print("+");
//					}
//					System.out.println();
			}
		}
		threadLocalTime.remove();
	}

	record Time(Map<RaC, Long> ra2ms, List<Long> synthms) {
	}

	record RaC(RA ra, FillingConstraint c) {
		@Override
		public String toString() {
			return ra + "\t" + c;
		}
	}
}
