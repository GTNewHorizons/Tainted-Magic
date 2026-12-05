package taintedmagic.common.items.tools;

import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;

import org.apache.commons.lang3.tuple.MutablePair;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import taintedmagic.client.handler.DashboardHud;
import taintedmagic.client.model.ModelKatana;
import taintedmagic.client.model.ModelSaya;
import taintedmagic.common.TaintedMagic;
import taintedmagic.common.entities.EntityTaintBubble;
import taintedmagic.common.network.PacketHandler;
import taintedmagic.common.network.PacketKatanaAttack;
import thaumcraft.api.IRepairable;
import thaumcraft.api.IWarpingGear;
import thaumcraft.common.config.Config;
import thaumcraft.common.entities.projectile.EntityExplosiveOrb;

public class ItemKatana extends Item implements IWarpingGear, IRepairable {

    public static final int SUBTYPES = 3;
    public static final float HUD_SCALE = 0.315F;
    public static final int HUD_RUNE_SIZE = 16;
    public static final int HUD_RUNE_COUNT = 16;
    public static final int HUD_WIDTH = Math.round(HUD_RUNE_COUNT * HUD_RUNE_SIZE * HUD_SCALE);
    public static final int HUD_HEIGHT = Math.round(HUD_RUNE_SIZE * HUD_SCALE) + 1;

    public static final ResourceLocation textureThaumium = new ResourceLocation(
            "taintedmagic:textures/models/ModelKatanaThaumium.png");
    public static final ResourceLocation textureVoidmetal = new ResourceLocation(
            "taintedmagic:textures/models/ModelKatanaVoidmetal.png");
    public static final ResourceLocation textureShadowmetal = new ResourceLocation(
            "taintedmagic:textures/models/ModelKatanaShadowmetal.png");

    public static final ModelKatana katana = new ModelKatana();
    public static final ModelSaya saya = new ModelSaya();

    public static float ticksEquipped = 0F;

    public ItemKatana() {
        this.setCreativeTab(TaintedMagic.tabTaintedMagic);
        this.setUnlocalizedName("ItemKatana");
        this.setHasSubtypes(true);
        this.setMaxStackSize(1);
    }

    @Override
    public boolean hitEntity(ItemStack s, EntityLivingBase e, EntityLivingBase p) {
        if (!e.worldObj.isRemote && (!(e instanceof EntityPlayer) || !(p instanceof EntityPlayer)
                || MinecraftServer.getServer().isPVPEnabled())) {
            try {
                if (s.getItemDamage() == 1) {
                    e.addPotionEffect(new PotionEffect(Potion.weakness.getId(), 60));
                    e.addPotionEffect(new PotionEffect(Potion.hunger.getId(), 120));
                }
                if (s.getItemDamage() == 2) {
                    e.addPotionEffect(new PotionEffect(Potion.moveSlowdown.getId(), 120, 2));
                    e.addPotionEffect(new PotionEffect(Config.potionBlurredID, 120));
                }
            } catch (Exception ex) {}
            if (hasAnyInscription(s)) {
                switch (getInscription(s)) {
                    case 0: {
                        e.attackEntityFrom(
                                DamageSource.causePlayerDamage((EntityPlayer) p).setFireDamage()
                                        .setDamageBypassesArmor(),
                                getAttackDamage(s));
                        e.setFire(5);
                        break;
                    }
                    case 1: {
                        e.attackEntityFrom(
                                DamageSource.causePlayerDamage((EntityPlayer) p).setMagicDamage()
                                        .setDamageBypassesArmor(),
                                getAttackDamage(s));

                        try {
                            e.addPotionEffect(new PotionEffect(Config.potionTaintPoisonID, 100));
                        } catch (Exception ex) {}
                        break;
                    }
                    case 2: {
                        e.attackEntityFrom(
                                DamageSource.wither.setMagicDamage().setDamageBypassesArmor(),
                                getAttackDamage(s));

                        try {
                            e.addPotionEffect(new PotionEffect(Potion.wither.id, 60));
                        } catch (Exception ex) {}
                        break;
                    }
                }
            } else e.attackEntityFrom(DamageSource.causePlayerDamage((EntityPlayer) p), getAttackDamage(s));
        }
        p.worldObj.playSoundAtEntity(p, "thaumcraft:swing", 0.5F + (float) Math.random(), 0.5F + (float) Math.random());

        return super.hitEntity(s, e, p);
    }

    @Override
    public boolean isFull3D() {
        return true;
    }

    @Override
    public boolean canHarvestBlock(Block b, ItemStack s) {
        return false;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack s) {
        return EnumAction.bow;
    }

    @SideOnly(Side.CLIENT)
    public void getSubItems(Item i, CreativeTabs c, List l) {
        for (int a = 0; a < SUBTYPES; a++) l.add(new ItemStack(this, 1, a));
    }

    public String getUnlocalizedName(ItemStack s) {
        return super.getUnlocalizedName() + "." + s.getItemDamage();
    }

    @Override
    public void addInformation(ItemStack s, EntityPlayer p, List l, boolean b) {
        if (s.getItemDamage() == 1)
            l.add(EnumChatFormatting.GOLD + StatCollector.translateToLocal("enchantment.special.sapgreat"));
        l.add(" ");
        l.add("\u00A79+" + getAttackDamage(s) + " " + StatCollector.translateToLocal("text.attackdamage"));

        if (s.hasTagCompound() && s.stackTagCompound.hasKey("inscription")) {
            l.add(
                    EnumChatFormatting.GOLD + StatCollector.translateToLocal(
                            "text.katana.inscription." + s.stackTagCompound.getInteger("inscription")));
        }
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return EnumRarity.uncommon;
    }

    public static float getAttackDamage(ItemStack s) {
        switch (s.getItemDamage()) {
            case 0:
                return 14.25F;
            case 1:
                return 17.55F;
            case 2:
                return 20.75F;
        }
        return 0;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack s) {
        return 72000;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        p.setItemInUse(s, getMaxItemUseDuration(s));
        return s;
    }

    @Override
    public void onUsingTick(ItemStack s, EntityPlayer p, int i) {
        super.onUsingTick(s, p, i);

        float j = 1.0F + ((float) Math.random() * 0.25F);
        if (p.ticksExisted % 5 == 0) p.worldObj.playSoundAtEntity(p, "thaumcraft:wind", j * 0.1F, j);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack s, World w, EntityPlayer p, int i) {
        super.onPlayerStoppedUsing(s, w, p, i);
        Random r = new Random();

        int ticksInUse = getMaxItemUseDuration(s) - i;
        boolean fullyCharged = ticksInUse >= 30;

        if (!hasAnyInscription(s) || !fullyCharged || p.isSneaking() || getInscription(s) == 2) {

            if (w.isRemote) {
                MovingObjectPosition mop = Minecraft.getMinecraft().objectMouseOver;
                if (mop.entityHit != null) {
                    PacketHandler.INSTANCE.sendToServer(new PacketKatanaAttack(mop.entityHit));
                }
                p.swingItem();
            } else {
                // 20 ticks to account for network lag
                EventHandler.ticksInUse.put(p, MutablePair.of(20, ticksInUse));
            }
            p.worldObj.playSoundAtEntity(
                    p,
                    "thaumcraft:swing",
                    0.5F + (float) Math.random(),
                    0.5F + (float) Math.random());
        } else if (hasAnyInscription(s) && fullyCharged && !p.isSneaking()) {
            switch (getInscription(s)) {
                case 0: {
                    EntityExplosiveOrb proj = new EntityExplosiveOrb(w, p);
                    proj.posX += proj.motionX;
                    proj.posY += proj.motionY;
                    proj.posZ += proj.motionZ;
                    if (!w.isRemote) w.spawnEntityInWorld(proj);
                    p.swingItem();
                    break;
                }
                case 1: {
                    for (int a = 0; a < 50; a++) {
                        EntityTaintBubble proj = new EntityTaintBubble(w, p, 5.0F, false);
                        proj.posX += proj.motionX;
                        proj.posY += proj.motionY;
                        proj.posZ += proj.motionZ;
                        proj.damage = getAttackDamage(s) * 0.2F;
                        if (!w.isRemote) w.spawnEntityInWorld(proj);
                        p.swingItem();
                    }
                    break;
                }
                default:
                    break;
            }
        }
    }

    @SideOnly(Side.CLIENT)
    public static void renderHUD(ScaledResolution r, EntityPlayer p, float pt) {
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack s = mc.thePlayer.getCurrentEquippedItem();
        Tessellator t = Tessellator.instance;

        boolean b = false;

        if (s != null && s.getItem() instanceof ItemKatana) b = true;
        else b = false;

        float time = 30F;
        if (b) ticksEquipped = Math.min(time, ticksEquipped + pt);
        else ticksEquipped = Math.max(0F, ticksEquipped - pt);

        float defAlpha = 0F;
        float fract = ticksEquipped / time;
        float a = fract;

        if ((b || ticksEquipped != 0) && (!TaintedMagic.isDashboardActive || DashboardHud.beginKatanaCharge())) {
            GL11.glPushMatrix();
            try {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                float tickFract = Math.min((float) p.getItemInUseDuration() / 30.0F, 1.0F);

                GL11.glTranslatef(
                        getHudX(r.getScaledWidth()),
                        getHudY(r.getScaledHeight(), p.capabilities.isCreativeMode),
                        0);
                GL11.glScalef(HUD_SCALE, HUD_SCALE, HUD_SCALE);

                mc.renderEngine.bindTexture(new ResourceLocation("thaumcraft:textures/misc/script.png"));

                for (int rune = 0; rune < HUD_RUNE_COUNT; rune++) {
                    float red = MathHelper.sin((p.ticksExisted + rune * 5) / 5.0F) * 0.1F + 0.8F;
                    float green = MathHelper.sin((p.ticksExisted + rune * 5) / 7.0F) * 0.1F + 0.7F;
                    float alpha = MathHelper.sin((p.ticksExisted + rune * 5) / 10.0F) * 0.3F;

                    float f = 0.0625F * rune;
                    float f1 = f + 0.0625F;
                    float f2 = 0.0F;
                    float f3 = 1.0F;

                    t.startDrawingQuads();

                    t.setBrightness(240);
                    t.setColorRGBA_F(red, green, 0.4F, (alpha + 0.7F) * a);
                    addRuneVertices(t, rune, alpha, f, f1, f2, f3);

                    t.draw();

                    if ((int) (16 * tickFract) > rune) {
                        t.startDrawingQuads();

                        t.setBrightness(240);
                        t.setColorRGBA_F(1.0F - (0.0625F * rune), 0.0F + (0.0625F * rune), 0.0F, 0.9F + alpha);
                        addRuneVertices(t, rune, alpha, f, f1, f2, f3);

                        t.draw();
                    }
                }
            } finally {
                GL11.glDisable(GL11.GL_BLEND);
                GL11.glDisable(GL12.GL_RESCALE_NORMAL);
                GL11.glPopMatrix();
                if (TaintedMagic.isDashboardActive) DashboardHud.endRender();
            }
        }
    }

    /** One rune of the row, grown by alpha on each side. */
    @SideOnly(Side.CLIENT)
    public static void addRuneVertices(Tessellator t, int rune, float alpha, float u, float u1, float v, float v1) {
        int left = rune * HUD_RUNE_SIZE;
        int right = left + HUD_RUNE_SIZE;
        t.addVertexWithUV(left - alpha, HUD_RUNE_SIZE + alpha, 0, u, v1);
        t.addVertexWithUV(right + alpha, HUD_RUNE_SIZE + alpha, 0, u1, v1);
        t.addVertexWithUV(right + alpha, -alpha, 0, u1, v);
        t.addVertexWithUV(left - alpha, -alpha, 0, u, v);
    }

    /** Right of the hotbar, kept fully on screen. */
    @SideOnly(Side.CLIENT)
    public static int getHudX(int screenWidth) {
        return MathHelper.clamp_int(Math.round((screenWidth / 2 + 725) * HUD_SCALE), 0, screenWidth - HUD_WIDTH);
    }

    /** Beside the hotbar, lower in creative where the missing hearts leave room, kept fully on screen. */
    @SideOnly(Side.CLIENT)
    public static int getHudY(int screenHeight, boolean creative) {
        int y = Math.round((screenHeight / 2 + (creative ? 805 : 755)) * HUD_SCALE);
        return MathHelper.clamp_int(y, 0, screenHeight - HUD_HEIGHT);
    }

    public static boolean hasAnyInscription(ItemStack s) {
        return s.hasTagCompound() && s.stackTagCompound.hasKey("inscription");
    }

    public static int getInscription(ItemStack s) {
        if (s.hasTagCompound() && s.stackTagCompound.hasKey("inscription"))
            return s.stackTagCompound.getInteger("inscription");
        else return 0;
    }

    public static ResourceLocation getTexture(ItemStack s) {
        switch (s.getItemDamage()) {
            case 0:
                return textureThaumium;
            case 1:
                return textureVoidmetal;
            case 2:
                return textureShadowmetal;
        }
        return null;
    }

    @Override
    public int getWarp(ItemStack s, EntityPlayer p) {
        return s.getItemDamage() == 0 ? 0 : s.getItemDamage() == 1 ? 3 : 7;
    }

    static {
        final EventHandler handler = new EventHandler();
        FMLCommonHandler.instance().bus().register(handler);
        MinecraftForge.EVENT_BUS.register(handler);
    }

    public static class EventHandler {

        public static WeakHashMap<EntityPlayer, MutablePair<Integer, Integer>> ticksInUse = new WeakHashMap<>();

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent e) {
            if (e.phase == TickEvent.Phase.END) {
                Iterator<MutablePair<Integer, Integer>> iter = ticksInUse.values().iterator();
                while (iter.hasNext()) {
                    MutablePair<Integer, Integer> next = iter.next();
                    if (next.left > 0) next.left--;
                    else iter.remove();
                }
            }
        }

        @SideOnly(Side.CLIENT)
        @SubscribeEvent
        public void onPlayerRender(RenderPlayerEvent.Specials.Post event) {
            if (event.entityLiving.getActivePotionEffect(Potion.invisibility) != null) return;

            EntityPlayer p = event.entityPlayer;

            for (int i = 0; i < p.inventory.getSizeInventory(); i++) {
                if (p.inventory.getStackInSlot(i) != null
                        && p.inventory.getStackInSlot(i).getItem() instanceof ItemKatana) {
                    ItemStack s = p.inventory.getStackInSlot(i);

                    GL11.glPushMatrix();

                    int light = p.getBrightnessForRender(0);
                    int lightmapX = light % 65536;
                    int lightmapY = light / 65536;
                    OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightmapX, lightmapY);

                    GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

                    GL11.glPushMatrix();

                    GL11.glScalef(0.5F, 0.5F, 0.5F);
                    GL11.glRotatef(55, 1.0F, 0.0F, 0.0F);
                    GL11.glRotatef(180, 0.0F, 1.0F, 0.0F);

                    GL11.glTranslatef(-0.6F, 2.25F, 1.25F);

                    Minecraft.getMinecraft().renderEngine.bindTexture(getTexture(s));
                    saya.render(0.0625F);

                    GL11.glPopMatrix();

                    if (p.getHeldItem() == null || p.getHeldItem() != s) {
                        GL11.glPushMatrix();

                        GL11.glScalef(0.5F, 0.5F, 0.5F);
                        GL11.glRotatef(55, 1.0F, 0.0F, 0.0F);
                        GL11.glRotatef(180, 0.0F, 1.0F, 0.0F);

                        GL11.glTranslatef(-0.6F, 2.25F, 1.25F);

                        Minecraft.getMinecraft().renderEngine.bindTexture(getTexture(s));
                        katana.render(0.0625F);

                        GL11.glPopMatrix();
                    }

                    GL11.glPopMatrix();

                    break;
                }
            }
        }
    }
}
