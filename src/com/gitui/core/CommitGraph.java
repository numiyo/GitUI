package com.gitui.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 提交历史泳道布局算法。
 * 每一行记录提交所在泳道、该行顶部/底部各泳道的期望提交哈希，
 * 以及合并提交的父提交目标泳道，供绘制 Git 提交图。
 */
public final class CommitGraph {

    public static class Row {
        public final CommitInfo commit;
        public final int lane;
        public final boolean newLane;
        public final List<String> lanesBefore;
        public final List<String> lanesAfter;
        public final List<Integer> parentLanes;
        public final int laneCount;

        Row(CommitInfo commit, int lane, boolean newLane, List<String> lanesBefore,
            List<String> lanesAfter, List<Integer> parentLanes, int laneCount) {
            this.commit = commit;
            this.lane = lane;
            this.newLane = newLane;
            this.lanesBefore = lanesBefore;
            this.lanesAfter = lanesAfter;
            this.parentLanes = parentLanes;
            this.laneCount = laneCount;
        }
    }

    private CommitGraph() {
    }

    public static List<Row> layout(List<CommitInfo> commits) {
        Map<String, Integer> rowOf = new HashMap<>();
        for (int i = 0; i < commits.size(); i++) {
            rowOf.put(commits.get(i).getHash(), i);
        }

        List<Row> rows = new ArrayList<>();
        List<String> lanes = new ArrayList<>();
        int maxLanes = 1;

        for (CommitInfo commit : commits) {
            List<String> before = new ArrayList<>(lanes);
            int lane = before.indexOf(commit.getHash());
            boolean newLane = lane < 0;
            if (newLane) {
                lane = freeLane(before);
                while (before.size() <= lane) {
                    before.add(null);
                }
            }

            List<String> after = new ArrayList<>(before);
            after.set(lane, null);

            List<Integer> parentLanes = new ArrayList<>();
            for (int p = 0; p < commit.getParents().size(); p++) {
                String parent = commit.getParents().get(p);
                if (!rowOf.containsKey(parent)) {
                    continue;
                }
                int existing = after.indexOf(parent);
                if (existing >= 0) {
                    parentLanes.add(existing);
                } else {
                    int target = p == 0 ? lane : freeLane(after);
                    while (after.size() <= target) {
                        after.add(null);
                    }
                    after.set(target, parent);
                    parentLanes.add(target);
                }
            }

            while (!after.isEmpty() && after.get(after.size() - 1) == null) {
                after.remove(after.size() - 1);
            }

            int laneCount = Math.max(1, Math.max(before.size(), after.size()));
            for (int pl : parentLanes) {
                laneCount = Math.max(laneCount, pl + 1);
            }
            maxLanes = Math.max(maxLanes, laneCount);
            rows.add(new Row(commit, lane, newLane, before, after, parentLanes, laneCount));
            lanes = after;
        }

        List<Row> normalized = new ArrayList<>(rows.size());
        for (Row row : rows) {
            normalized.add(new Row(row.commit, row.lane, row.newLane, row.lanesBefore,
                    row.lanesAfter, row.parentLanes, maxLanes));
        }
        return normalized;
    }

    private static int freeLane(List<String> lanes) {
        for (int i = 0; i < lanes.size(); i++) {
            if (lanes.get(i) == null) {
                return i;
            }
        }
        return lanes.size();
    }
}
