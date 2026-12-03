package net.parkabird.changedsynergy.ai;

import java.lang.ref.WeakReference;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.LiteralContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Splices nicknames into existing formatted display names so upstream rank prefixes,
 * suffixes, colors, and interactive styles (for example from FTB Ranks) are preserved.
 */
public final class PlayerDisplayNameHelper {
    private static final ThreadLocal<LastReplacement> LAST_REPLACEMENT = new ThreadLocal<>();

    private record LastReplacement(WeakReference<Object> eventRef, String activeName) {}

    private PlayerDisplayNameHelper() {}

    public static void applyNickname(PlayerEvent.NameFormat event, Component replacement) {
        String rawUsername = event.getUsername().getString();
        String primaryTarget = activeTargetFor(event, rawUsername);
        Component updated = replaceInComponent(event.getDisplayname(), primaryTarget, rawUsername, replacement);
        event.setDisplayname(updated);
        recordReplacement(event, replacement.getString());
    }

    public static void applyTabNickname(PlayerEvent.TabListNameFormat event, Component replacement) {
        Component existing = event.getDisplayName();
        if (existing == null) {
            event.setDisplayName(replacement.copy());
            recordReplacement(event, replacement.getString());
            return;
        }
        String rawUsername = event.getEntity().getGameProfile().getName();
        String primaryTarget = activeTargetFor(event, rawUsername);
        Component updated = replaceInComponent(existing, primaryTarget, rawUsername, replacement);
        event.setDisplayName(updated);
        recordReplacement(event, replacement.getString());
    }

    public static Component replaceUsername(
            @Nullable Component existing,
            String targetName,
            Component replacement) {
        if (existing == null || targetName == null || targetName.isEmpty()) {
            return replacement.copy();
        }
        Component result = tryReplace(existing, targetName, replacement);
        return result != null ? result : replacement.copy();
    }

    private static Component replaceInComponent(
            @Nullable Component existing,
            String primaryTarget,
            String fallbackTarget,
            Component replacement) {
        if (existing == null) {
            return replacement.copy();
        }
        if (primaryTarget != null && !primaryTarget.isEmpty()) {
            Component result = tryReplace(existing, primaryTarget, replacement);
            if (result != null) {
                return result;
            }
        }
        if (fallbackTarget != null && !fallbackTarget.isEmpty() && !fallbackTarget.equals(primaryTarget)) {
            Component result = tryReplace(existing, fallbackTarget, replacement);
            if (result != null) {
                return result;
            }
        }
        return replacement.copy();
    }

    @Nullable
    private static Component tryReplace(Component existing, String targetName, Component replacement) {
        boolean[] replaced = new boolean[1];
        Component exact = visit(existing, targetName, replacement, true, replaced);
        if (replaced[0]) {
            return exact;
        }
        Component boundary = visit(existing, targetName, replacement, false, replaced);
        return replaced[0] ? boundary : null;
    }

    private static Component visit(
            Component node,
            String targetName,
            Component replacement,
            boolean exactOnly,
            boolean[] replaced) {
        if (replaced[0]) {
            return node.copy();
        }
        if (node.getContents() instanceof LiteralContents literal) {
            String text = literal.text();
            if (exactOnly) {
                if (text.equals(targetName)) {
                    replaced[0] = true;
                    return wrapReplacement(node, replacement);
                }
            } else {
                int idx = findBoundaryMatch(text, targetName);
                if (idx >= 0) {
                    replaced[0] = true;
                    return spliceLiteral(node, text, idx, targetName.length(), replacement);
                }
            }
        } else if (node.getContents() instanceof TranslatableContents translatable) {
            Object[] args = translatable.getArgs();
            Object[] nextArgs = null;
            for (int i = 0; i < args.length && !replaced[0]; i++) {
                Object arg = args[i];
                if (arg instanceof Component argComponent) {
                    Component updatedArg = visit(argComponent, targetName, replacement, exactOnly, replaced);
                    if (replaced[0]) {
                        nextArgs = args.clone();
                        nextArgs[i] = updatedArg;
                    }
                } else if (arg instanceof String argString) {
                    Component updatedString = replaceStringArg(argString, targetName, replacement, exactOnly, replaced);
                    if (updatedString != null) {
                        nextArgs = args.clone();
                        nextArgs[i] = updatedString;
                    }
                }
            }
            if (replaced[0] && nextArgs != null) {
                MutableComponent rebuilt = MutableComponent.create(
                        new TranslatableContents(translatable.getKey(), translatable.getFallback(), nextArgs))
                        .withStyle(node.getStyle());
                for (Component sibling : node.getSiblings()) {
                    rebuilt.append(sibling.copy());
                }
                return rebuilt;
            }
        }

        if (node.getSiblings().isEmpty()) {
            return node.copy();
        }
        MutableComponent rebuilt = MutableComponent.create(node.getContents()).withStyle(node.getStyle());
        for (Component sibling : node.getSiblings()) {
            rebuilt.append(replaced[0] ? sibling.copy() : visit(sibling, targetName, replacement, exactOnly, replaced));
        }
        return rebuilt;
    }

    @Nullable
    private static Component replaceStringArg(
            String text,
            String targetName,
            Component replacement,
            boolean exactOnly,
            boolean[] replaced) {
        if (exactOnly) {
            if (text.equals(targetName)) {
                replaced[0] = true;
                return replacement.copy();
            }
            return null;
        }
        int idx = findBoundaryMatch(text, targetName);
        if (idx < 0) {
            return null;
        }
        replaced[0] = true;
        return spliceLiteralText(Style.EMPTY, java.util.List.of(), text, idx, targetName.length(), replacement);
    }

    private static Component wrapReplacement(Component originalNode, Component replacement) {
        Style style = originalNode.getStyle();
        if (style.isEmpty() && originalNode.getSiblings().isEmpty()) {
            return replacement.copy();
        }
        MutableComponent container = Component.empty().withStyle(style);
        container.append(replacement.copy());
        for (Component sibling : originalNode.getSiblings()) {
            container.append(sibling.copy());
        }
        return container;
    }

    private static Component spliceLiteral(
            Component originalNode,
            String text,
            int idx,
            int length,
            Component replacement) {
        return spliceLiteralText(
                originalNode.getStyle(),
                originalNode.getSiblings(),
                text,
                idx,
                length,
                replacement);
    }

    private static Component spliceLiteralText(
            Style style,
            java.util.List<Component> siblings,
            String text,
            int idx,
            int length,
            Component replacement) {
        String before = text.substring(0, idx);
        String after = text.substring(idx + length);
        if (before.isEmpty() && after.isEmpty() && style.isEmpty() && siblings.isEmpty()) {
            return replacement.copy();
        }
        MutableComponent out = before.isEmpty()
                ? Component.empty().withStyle(style)
                : Component.literal(before).withStyle(style);
        out.append(replacement.copy());
        if (!after.isEmpty()) {
            out.append(Component.literal(after));
        }
        for (Component sibling : siblings) {
            out.append(sibling.copy());
        }
        return out;
    }

    static int findBoundaryMatch(String text, String targetName) {
        int searchFrom = text.length();
        while (searchFrom >= 0) {
            int idx = text.lastIndexOf(targetName, searchFrom);
            if (idx < 0) {
                return -1;
            }
            int end = idx + targetName.length();
            boolean leftOk = idx == 0
                    || !isWordChar(text.charAt(idx - 1))
                    || (idx >= 2 && text.charAt(idx - 2) == '\u00A7');
            boolean rightOk = end == text.length() || !isWordChar(text.charAt(end));
            if (leftOk && rightOk) {
                return idx;
            }
            searchFrom = idx - 1;
        }
        return -1;
    }

    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static String activeTargetFor(Object event, String fallback) {
        LastReplacement last = LAST_REPLACEMENT.get();
        if (last != null && last.eventRef().get() == event && !last.activeName().isEmpty()) {
            return last.activeName();
        }
        return fallback;
    }

    private static void recordReplacement(Object event, String activeName) {
        LAST_REPLACEMENT.set(new LastReplacement(new WeakReference<>(event), activeName));
    }
}
