package net.parkabird.changedsynergy.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

class PlayerDisplayNameHelperTest {
    @Test
    void replacesPlainUsername() {
        Component existing = Component.literal("GoofyRaspberry");
        Component result = PlayerDisplayNameHelper.replaceUsername(
                existing, "GoofyRaspberry", Component.literal("787"));
        assertEquals("787", result.getString());
    }

    @Test
    void preservesFtbRanksMultiSiblingPrefixAndColors() {
        HoverEvent hover = new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Mod rank"));
        Component existing = Component.empty()
                .append(Component.literal("["))
                .append(Component.literal("Moderator").withStyle(Style.EMPTY.withColor(ChatFormatting.RED).withHoverEvent(hover)))
                .append(Component.literal("] "))
                .append(Component.literal("GoofyRaspberry"));

        Component result = PlayerDisplayNameHelper.replaceUsername(
                existing, "GoofyRaspberry", Component.literal("787"));

        assertEquals("[Moderator] 787", result.getString());
        assertEquals(4, result.getSiblings().size());
        Style modStyle = result.getSiblings().get(1).getStyle();
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.RED), modStyle.getColor());
        assertNotNull(modStyle.getHoverEvent());
        assertEquals("Mod rank", modStyle.getHoverEvent().getValue(HoverEvent.Action.SHOW_TEXT).getString());
    }

    @Test
    void preservesLegacySectionCodePrefix() {
        Component existing = Component.literal("\u00A7f[\u00A7cModerator\u00A7f] \u00A7rGoofyRaspberry");
        Component result = PlayerDisplayNameHelper.replaceUsername(
                existing, "GoofyRaspberry", Component.literal("787"));
        assertEquals("\u00A7f[\u00A7cModerator\u00A7f] \u00A7r787", result.getString());
    }

    @Test
    void preservesStyleOnColoredUsername() {
        Component existing = Component.literal("GoofyRaspberry").withStyle(ChatFormatting.GREEN);
        Component result = PlayerDisplayNameHelper.replaceUsername(
                existing, "GoofyRaspberry", Component.literal("787"));
        assertEquals("787", result.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), result.getStyle().getColor());
    }

    @Test
    void preservesPrefixAndSuffixInSingleLiteral() {
        Component existing = Component.literal("[Moderator] GoofyRaspberry [VIP]");
        Component result = PlayerDisplayNameHelper.replaceUsername(
                existing, "GoofyRaspberry", Component.literal("787"));
        assertEquals("[Moderator] 787 [VIP]", result.getString());
    }

    @Test
    void avoidsCorruptingPrefixSubstringMatchingShortUsername() {
        Component existing = Component.literal("[Moderator] Mod");
        Component result = PlayerDisplayNameHelper.replaceUsername(
                existing, "Mod", Component.literal("787"));
        assertEquals("[Moderator] 787", result.getString());
    }

    @Test
    void replacesInsideTranslatableArguments() {
        Component existing = Component.translatable(
                "[%s] %s",
                Component.literal("Moderator").withStyle(ChatFormatting.RED),
                Component.literal("GoofyRaspberry"));
        Component result = PlayerDisplayNameHelper.replaceUsername(
                existing, "GoofyRaspberry", Component.literal("787"));
        assertEquals("[Moderator] 787", result.getString());
    }

    @Test
    void preservesClickEventsOnPrefixSiblings() {
        ClickEvent click = new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/msg GoofyRaspberry ");
        Component existing = Component.empty()
                .append(Component.literal("[Moderator] ").withStyle(Style.EMPTY.withClickEvent(click)))
                .append(Component.literal("GoofyRaspberry"));

        Component result = PlayerDisplayNameHelper.replaceUsername(
                existing, "GoofyRaspberry", Component.literal("787"));
        assertEquals("[Moderator] 787", result.getString());
        assertEquals(click, result.getSiblings().get(0).getStyle().getClickEvent());
    }

    @Test
    void chainedNicknameReplacementsPreserveRankPrefix() {
        Component rankFormatted = Component.empty()
                .append(Component.literal("["))
                .append(Component.literal("Moderator").withStyle(ChatFormatting.RED))
                .append(Component.literal("] "))
                .append(Component.literal("GoofyRaspberry"));

        Component afterTrueTransfur = PlayerDisplayNameHelper.replaceUsername(
                rankFormatted, "GoofyRaspberry", Component.literal("Dark Latex Wolf"));
        assertEquals("[Moderator] Dark Latex Wolf", afterTrueTransfur.getString());

        Component afterRoleplay = PlayerDisplayNameHelper.replaceUsername(
                afterTrueTransfur, "Dark Latex Wolf", Component.literal("787"));
        assertEquals("[Moderator] 787", afterRoleplay.getString());
        assertEquals(
                TextColor.fromLegacyFormat(ChatFormatting.RED),
                afterRoleplay.getSiblings().get(1).getStyle().getColor());
    }

    @Test
    void fallsBackCleanlyWhenUsernameAbsent() {
        Component unrelated = Component.literal("[CustomTag]");
        Component result = PlayerDisplayNameHelper.replaceUsername(
                unrelated, "GoofyRaspberry", Component.literal("787"));
        assertEquals("787", result.getString());
    }

    @Test
    void preservesRankAroundTabListCompositeName() {
        Component tabFormatted = Component.empty()
                .append(Component.literal("[Moderator] ").withStyle(ChatFormatting.RED))
                .append(Component.literal("GoofyRaspberry"));
        Component composite = Component.literal("787").append(" · ").append("GoofyRaspberry");

        Component result = PlayerDisplayNameHelper.replaceUsername(
                tabFormatted, "GoofyRaspberry", composite);
        assertEquals("[Moderator] 787 · GoofyRaspberry", result.getString());
    }
}
