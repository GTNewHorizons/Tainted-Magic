package taintedmagic.client.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizons.dashboard.api.HudBounds;
import com.gtnewhorizons.dashboard.api.HudElement;
import com.gtnewhorizons.dashboard.api.HudRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import taintedmagic.common.items.tools.ItemKatana;
import taintedmagic.common.items.tools.ItemThaumicDisassembler;
import taintedmagic.common.registry.ItemRegistry;

/**
 * Lets players move, resize and hide the Katana charge runes and the Thaumic Disassembler mode text in Dashboard's HUD
 * editor. The only class using Dashboard, so only call it while Dashboard is loaded. The default bounds come from the
 * items, which place the real drawing.
 */
@SideOnly(Side.CLIENT)
public final class DashboardHud {

    private static final ResourceLocation RUNES = new ResourceLocation("thaumcraft", "textures/misc/script.png");
    private static final int FAST_MODE = 2;

    private static ItemStack sampleDisassembler;

    private static final HudElement KATANA_CHARGE = new HudElement(
            "taintedmagic:katana_charge",
            DashboardHud::getKatanaBounds);

    private static final HudElement DISASSEMBLER_MODE = new HudElement(
            "taintedmagic:disassembler_mode",
            DashboardHud::getDisassemblerBounds);

    private DashboardHud() {}

    public static void register() {
        KATANA_CHARGE.setPreview(
                (screenWidth, screenHeight) -> HudRegistry
                        .render(KATANA_CHARGE, () -> drawKatanaPreview(getKatanaBounds(screenWidth, screenHeight))));
        DISASSEMBLER_MODE.setPreview(
                (screenWidth, screenHeight) -> HudRegistry.render(
                        DISASSEMBLER_MODE,
                        () -> drawDisassemblerPreview(getDisassemblerBounds(screenWidth, screenHeight))));
        HudRegistry.register(KATANA_CHARGE);
        HudRegistry.register(DISASSEMBLER_MODE);
    }

    // False means the player hid the element, so skip drawing it and do not call endRender()

    public static boolean beginKatanaCharge() {
        return HudRegistry.beginRender(KATANA_CHARGE);
    }

    public static boolean beginDisassemblerMode() {
        return HudRegistry.beginRender(DISASSEMBLER_MODE);
    }

    public static void endRender() {
        HudRegistry.endRender();
    }

    public static boolean isEditorOpen() {
        return HudRegistry.isLayoutScreenOpen();
    }

    private static HudBounds getKatanaBounds(int screenWidth, int screenHeight) {
        return new HudBounds(
                ItemKatana.getHudX(screenWidth),
                ItemKatana.getHudY(screenHeight, isCreative()),
                ItemKatana.HUD_WIDTH,
                ItemKatana.HUD_HEIGHT);
    }

    private static HudBounds getDisassemblerBounds(int screenWidth, int screenHeight) {
        int width = ItemThaumicDisassembler.getHudWidth(getDisassemblerText());
        return new HudBounds(
                ItemThaumicDisassembler.getHudX(screenWidth, width),
                ItemThaumicDisassembler.getHudY(screenHeight, isCreative()),
                width,
                ItemThaumicDisassembler.HUD_HEIGHT);
    }

    private static boolean isCreative() {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        return player != null && player.capabilities.isCreativeMode;
    }

    /** The real text of the held Disassembler, or of a sample one in Fast mode. */
    private static String getDisassemblerText() {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        ItemStack held = player != null ? player.getCurrentEquippedItem() : null;
        if (held == null || !(held.getItem() instanceof ItemThaumicDisassembler)) {
            held = getSampleDisassembler();
        }
        return ItemThaumicDisassembler.getHudText(held);
    }

    private static ItemStack getSampleDisassembler() {
        if (sampleDisassembler == null) {
            sampleDisassembler = new ItemStack(ItemRegistry.ItemThaumicDisassembler);
            sampleDisassembler.setTagCompound(new NBTTagCompound());
            sampleDisassembler.stackTagCompound.setInteger(ItemThaumicDisassembler.TAG_MODE, FAST_MODE);
        }
        return sampleDisassembler;
    }

    /** Like the real runes, the first half charged. */
    private static void drawKatanaPreview(HudBounds bounds) {
        Minecraft.getMinecraft().renderEngine.bindTexture(RUNES);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(bounds.x, bounds.y, 0);
            GL11.glScalef(ItemKatana.HUD_SCALE, ItemKatana.HUD_SCALE, 1);
            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            for (int rune = 0; rune < ItemKatana.HUD_RUNE_COUNT; rune++) {
                if (rune < ItemKatana.HUD_RUNE_COUNT / 2) {
                    tessellator.setColorRGBA_F(1 - rune / 16f, rune / 16f, 0, 0.9f);
                } else {
                    tessellator.setColorRGBA_F(0.8f, 0.7f, 0.4f, 0.7f);
                }
                float u = rune / 16f;
                ItemKatana.addRuneVertices(tessellator, rune, 0, u, u + 1 / 16f, 0, 1);
            }
            tessellator.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glDisable(GL11.GL_BLEND);
        }
    }

    private static void drawDisassemblerPreview(HudBounds bounds) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(bounds.x, bounds.y, 0);
            GL11.glScalef(ItemThaumicDisassembler.HUD_SCALE, ItemThaumicDisassembler.HUD_SCALE, 1);
            Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(getDisassemblerText(), 0, 0, 0xFFFFFF);
        } finally {
            GL11.glPopMatrix();
        }
    }
}
