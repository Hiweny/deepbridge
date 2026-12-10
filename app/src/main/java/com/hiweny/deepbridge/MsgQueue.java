package com.hiweny.deepbridge;

import org.json.JSONObject;

import java.util.ArrayDeque;

/**
 * 每个微信用户的消息队列：支持带超时的取消息、命令插队（putFirst）与唤醒。
 * 用于「会话泵」模型——同一用户的所有消息由单个工作线程按合并/打断规则顺序处理。
 */
final class MsgQueue {
    private final ArrayDeque<JSONObject> q = new ArrayDeque<>();

    synchronized void put(JSONObject m) {
        q.addLast(m);
        notifyAll();
    }

    synchronized void putFirst(JSONObject m) {
        q.addFirst(m);
        notifyAll();
    }

    synchronized boolean isEmpty() { return q.isEmpty(); }

    synchronized int size() { return q.size(); }

    synchronized void wake() { notifyAll(); }

    synchronized void clear() { q.clear(); }

    /** 当前队列快照（供判断是否有“新的用户对话”在等待，不弹出）。 */
    synchronized java.util.List<JSONObject> snapshot() {
        return new java.util.ArrayList<>(q);
    }

    /** 等待并取出队首；超时返回 null。 */
    synchronized JSONObject poll(long timeoutMs) {
        long end = System.currentTimeMillis() + Math.max(0, timeoutMs);
        while (q.isEmpty()) {
            long remain = end - System.currentTimeMillis();
            if (remain <= 0) return null;
            try { wait(remain); } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return q.pollFirst();
    }
}
