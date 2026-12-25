package friends.russian;

import com.rieno.gadgetsandgizmos.lib.documentation.MarkdownDocument;
import com.rieno.gadgetsandgizmos.lib.documentation.MarkdownDocument.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** An optional integration. The mod creates fragment IDs from the English heading text. */
public final class GuidePages {
    private GuidePages() {}

    public static MarkdownDocument render(MarkdownDocument original, String source) {
        String text = Tables.markdown(source);
        if (text == source) return original;
        var translated = MarkdownDocument.parse(text);
        var anchors = new ArrayList<Map<String, String>>();
        collect(original.nodes(), anchors);
        int[] index = {0};
        var nodes = localize(translated.nodes(), anchors, index);
        if (index[0] != anchors.size()) return original;
        return new MarkdownDocument(nodes);
    }

    private static void collect(List<Node> nodes, List<Map<String, String>> result) {
        for (var node : nodes) {
            if (node.tag().matches("h[1-6]")) result.add(node.attributes());
            collect(node.children(), result);
        }
    }

    private static List<Node> localize(List<Node> nodes, List<Map<String, String>> anchors, int[] index) {
        if (nodes.isEmpty()) return nodes;
        var result = new ArrayList<Node>(nodes.size());
        for (var node : nodes) {
            var attributes = node.attributes();
            if (node.tag().matches("h[1-6]")) {
                int i = index[0]++;
                if (i < anchors.size()) attributes = anchors.get(i);
            }
            result.add(new Node(node.tag(), node.text(), attributes, localize(node.children(), anchors, index)));
        }
        return List.copyOf(result);
    }
}
