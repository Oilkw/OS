

package pryaniki.modules.module;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import pryaniki.modules.impl.combat.*;
import pryaniki.modules.impl.misc.*;
import pryaniki.modules.impl.movement.*;
import pryaniki.modules.impl.movement.Velocity;
import pryaniki.modules.impl.player.*;
import pryaniki.modules.impl.render.*;
import pryaniki.modules.impl.render.chams.Chams;

public class ModuleRepository {
    private final List<ModuleStructure> moduleStructures = new ArrayList<ModuleStructure>();
    private final List<ModuleStructure> hiddenModules = new ArrayList<ModuleStructure>();
    private final Set<Class<?>> registeredClasses = new HashSet<Class<?>>();

    public void setup() {
        this.builder().add(new Hud()).add(new HpFix()).add(new Aura()).add(new AutoExplosion()).add(new AutoBamboo()).add(new TargetPearl()).add(new AutoLes()).add(new AutoCrystal()).add(new AutoFarm()).add(new HpAlert()).add(new Wings()).add(new HitEffect()).add(new Esp()).add(new BlockESP()).add(new AutoTool()).add(new RegionExploit()).add(new WorldParticles()).add(new Arrows()).add(new Particles()).add(new AuctionHelper()).add(new GlassHands()).add(new MaceTarget()).add(new AimAssist()).add(new TriggerBot()).add(new BowSpammer()).add(new FakeLag()).add(new Ambience()).add(new AutoTotem()).add(new AutoArmor()).add(new TapeMouse()).add(new ElytraHelper()).add(new ChinaHat()).add(new AutoPotion()).add(new Jesus()).add(new ClientSounds()).add(new AutoGApple()).add(new ServerHelper()).add(new WindJump()).add(new WarpUtils()).add(new TargetESP()).add(new BlockOverlay()).add(new HitSound()).add(new ClickPearl()).add(new JumpCircle()).add(new ItemScroller()).add(new TargetStrafe()).add(new AutoLeave()).add(new Strafe()).add(new AutoDuel()).add(new NoWeb()).add(new AutoTpAccept()).add(new Spider()).add(new ClickFriend()).add(new FreeLook()).add(new Fly()).add(new ElytraMotion()).add(new GrimGlide()).add(new FullBright()).add(new CameraSettings()).add(new CinematicCamera()).add(new ItemPhysic()).add(new AspectRatio()).add(new NoDelay()).add(new ServerRPSpoofer()).add(new SeeInvisible()).add(new AntiAfk()).add(new AutoPilot()).add(new Scaffold()).add(new NoFallDamage()).add(new NoRender()).add(new ShiftTap()).add(new HitBoxModule()).add(new WaterSpeed()).add(new NameProtect()).add(new NoFriendDamage()).add(new ProjectileHelper()).add(new InventoryMove()).add(new ChestStealer()).add(new NoInteract()).add(new AntiBot()).add(new ViewModel()).add(new SuperFireWork()).add(new LongJump()).add(new ElytraTarget()).add(new FreeCam()).add(new Speed()).add(new AirJump()).add(new NoEntityTrace()).add(new AutoRespawn()).add(new AutoSwap()).add(new NoPush()).add(new OpenWall()).add(new AutoFish()).add(new NoSlow()).add(new Velocity()).add(new SwingAnimation()).add (new Chams()).add(new ShieldDesync()).add(new AutoSprint()).add(new PacketCriticals()).add(new TpsSync()).add(new ProjectilePrediction()).add(new KTLeave());
    }

    public ModuleBuilder builder() {
        return new ModuleBuilder(this);
    }

    void registerModule(ModuleStructure module, boolean hidden) {
        Class<?> clazz = module.getClass();
        if (this.registeredClasses.contains(clazz)) {
            throw new DuplicateModuleException(clazz.getSimpleName());
        }
        this.registeredClasses.add(clazz);
        if (hidden) {
            this.hiddenModules.add(module);
            module.setState(true);
        } else {
            this.moduleStructures.add(module);
        }
    }

    public List<ModuleStructure> modules() {
        return this.moduleStructures;
    }

    public List<ModuleStructure> hiddenModules() {
        return this.hiddenModules;
    }

    public List<ModuleStructure> allModules() {
        ArrayList<ModuleStructure> all = new ArrayList<ModuleStructure>(this.moduleStructures);
        all.addAll(this.hiddenModules);
        return all;
    }
}
