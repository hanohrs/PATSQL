package patsql.entity.table;

import java.util.Arrays;
import java.util.BitSet;
import java.util.stream.IntStream;

public class LeftJoinedBitTable extends BitTable {
	private final int leftCount;
	private int height;

	public LeftJoinedBitTable(Table[] tables, BitSet rowBits, int leftCount) {
		super(tables);
		this.rowBits = rowBits;
		this.leftCount = leftCount;
		height = -1;
	}

	@Override
	public Table toTable() {
		Table ret = new Table(schema());
		foreach(ret::addRow);
		return ret;
	}

	private void foreach(RowVisitor visitor) {
		Accessor acc = new Accessor(leftCount, tables);
		boolean leftHasCompanion = false;
		while (true) {
			int k = acc.serialIndex();
			if (rowBits.get(k)) {
				leftHasCompanion = true;
				visitor.f(row(acc));
			}

			Accessor.AccessorState state = acc.inc();
			switch (state) {
				case NORMAL:
					break;
				case END_OF_RIGHT_TABLES:
					if (!leftHasCompanion)
						visitor.f(leftOnlyRow(acc));
					leftHasCompanion = false;
					break;
				case END_OF_ALL_TABLES:
					return;
			}
		}
	}

	@Override
	public int height() {
		if (height == -1) {
			height = 0;
			foreach(cells -> height++);
		}
		return height;
	}

	private Cell[] row(Accessor acc) {
		Cell[] ret = new Cell[width()];
		int c = 0;
		for (int i = 0; i < tables.length; i++) {
			Table table = tables[i];
			for (Cell row : table.row(acc.indexes[i])) {
				ret[c] = row;
				c++;
			}
		}
		return ret;
	}

	private Cell[] leftOnlyRow(Accessor acc) {
		Cell[] ret = new Cell[width()];
		int c = 0;
		for (int i = 0; i < tables.length; i++) {
			Table table = tables[i];
			Cell[] cells;
			if (i < leftCount) {
				cells = table.row(acc.indexes[i]);
			} else {
				cells = new Cell[table.width()];
				Arrays.fill(cells, new Cell("null", Type.Null));
			}
			for (Cell row : cells) {
				ret[c] = row;
				c++;
			}
		}
		return ret;
	}

	private interface RowVisitor {
		void f(Cell[] row);
	}

	static class Accessor {
		final int[] indexes;
		private final int leftCount;
		private final int[] limits;

		public Accessor(int leftCount, Table... tables) {
			this.leftCount = leftCount;
			indexes = new int[tables.length];
			limits = limits(tables);
		}

		private static int[] limits(Table... tables) {
			int[] ret = new int[tables.length];
			for (int i = 0; i < ret.length; i++) {
				ret[i] = tables[i].height();
			}
			return ret;
		}

		public int serialIndex() {
			int[] rem = new int[indexes.length];
			rem[indexes.length - 1] = limits[indexes.length - 1];
			for (int i = indexes.length - 2; i >= 0; i--) {
				rem[i] = limits[i] * rem[i + 1];
			}

			int ret = 0;
			for (int i = 0; i < indexes.length - 1; i++) {
				ret += indexes[i] * rem[i + 1];
			}
			ret += indexes[indexes.length - 1];
			return ret;
		}

		public AccessorState inc() {
			for (int i = indexes.length - 1; i >= 0; i--) {
				if (indexes[i] < limits[i] - 1) {
					indexes[i]++;
					if (IntStream.range(leftCount, indexes.length)
							.allMatch(j -> indexes[j] == limits[j] - 1))
						return AccessorState.END_OF_RIGHT_TABLES;
					else
						return AccessorState.NORMAL;
				} else {
					indexes[i] = 0;
				}
			}
			return AccessorState.END_OF_ALL_TABLES;
		}

		enum AccessorState {
			NORMAL, END_OF_RIGHT_TABLES, END_OF_ALL_TABLES
		}

	}

}
