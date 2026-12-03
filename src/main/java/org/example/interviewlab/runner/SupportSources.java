package org.example.interviewlab.runner;

/**
 * Source of the helper node classes made available to learner solutions in the default package.
 */
final class SupportSources {

    static final String LIST_NODE = """
            public class ListNode {
                public int val;
                public ListNode next;
            
                public ListNode() {
                }
            
                public ListNode(int val) {
                    this.val = val;
                }
            
                public ListNode(int val, ListNode next) {
                    this.val = val;
                    this.next = next;
                }
            }
            """;
    static final String TREE_NODE = """
            public class TreeNode {
                public int val;
                public TreeNode left;
                public TreeNode right;
            
                public TreeNode() {
                }
            
                public TreeNode(int val) {
                    this.val = val;
                }
            
                public TreeNode(int val, TreeNode left, TreeNode right) {
                    this.val = val;
                    this.left = left;
                    this.right = right;
                }
            }
            """;

    private SupportSources() {
    }
}
