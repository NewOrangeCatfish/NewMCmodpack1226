package btcf.nmrecorder;

import net.minecraft.src.*;

import java.util.ArrayList;
import java.util.List;


/** /nmrec summon|list|note|snap|damage|status  (needs cheats / op level 2). */
public class RecCommand extends CommandBase {
    private static final String USAGE = "/nmrec summon <EntityName> [count] | list [filter] | note <text> | snap [radius] | damage all|key | status";

    @Override
    public String getCommandName() {
        return "nmrec";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public int compareTo(Object other) {
        return this.compareTo((ICommand) other);
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return USAGE;
    }

    private static void say(ICommandSender s, String text) {
        s.sendChatToPlayer(ChatMessageComponent.createFromText(text));
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) throw new WrongUsageException(USAGE);
        String sub = args[0].toLowerCase(java.util.Locale.ROOT);
        World world = sender.getEntityWorld();
        switch (sub) {
            case "status": {
                say(sender, "nm-recorder logging to " + (Recorder.dir() == null ? "(not open)" : Recorder.dir().getAbsolutePath())
                        + "; Nightmare Mode " + (NmState.present() ? "found" : "NOT found") + "; damage log: "
                        + (Recorder.allDamage() ? "everything" : "players, bosses") + "; hooks seen: " + Recorder.hooks());
                return;
            }
            case "damage": {
                boolean all = args.length > 1 && args[1].equalsIgnoreCase("all");
                Recorder.setAllDamage(all);
                say(sender, "damage log: " + (all ? "everything" : "players and bosses only"));
                return;
            }
            case "note": {
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i < args.length; i++) sb.append(i > 1 ? " " : "").append(args[i]);
                Recorder.log(Js.o().put("kind", "note").put("text", sb.toString()).put("day", Recorder.day(world))
                        .put("time", world.getWorldTime()));
                say(sender, "noted");
                return;
            }
            case "list": {
                String filter = args.length > 1 ? args[1].toLowerCase(java.util.Locale.ROOT) : "";
                List<String> names = new ArrayList<>();
                for (int id = 0; id < 4096; id++) {
                    String n = EntityList.getStringFromID(id);
                    if (n != null && n.toLowerCase(java.util.Locale.ROOT).contains(filter)) names.add(n);
                }
                say(sender, names.size() + " entities: " + String.join(", ", names));
                return;
            }
            case "snap": {
                double r = args.length > 1 ? Double.parseDouble(args[1]) : 32;
                ChunkCoordinates pc = sender.getPlayerCoordinates();
                int n = 0;
                for (Object o : new ArrayList<Object>(world.loadedEntityList)) {
                    if (o instanceof EntityLivingBase && !(o instanceof EntityPlayer)) {
                        Entity e = (Entity) o;
                        double dx = e.posX - pc.posX, dy = e.posY - pc.posY, dz = e.posZ - pc.posZ;
                        if (dx * dx + dy * dy + dz * dz <= r * r) {
                            Recorder.snapshot((EntityLivingBase) e, "manual");
                            n++;
                        }
                    }
                }
                say(sender, "snapshot of " + n + " mobs within " + r + " blocks");
                return;
            }
            case "summon": {
                if (args.length < 2) throw new WrongUsageException(USAGE);
                int count = args.length > 2 ? parseIntBounded(sender, args[2], 1, 50) : 1;
                ChunkCoordinates pc = sender.getPlayerCoordinates();
                int made = 0;
                for (int i = 0; i < count; i++) {
                    Entity e = EntityList.createEntityByName(args[1], world);
                    if (e == null) {
                        say(sender, "unknown entity '" + args[1] + "'. Try /nmrec list " + args[1].substring(0, Math.min(3, args[1].length())));
                        return;
                    }
                    // 5 blocks to the south-east of the player, spread out a little
                    e.setLocationAndAngles(pc.posX + 5.5 + i * 2, pc.posY, pc.posZ + 0.5, 0f, 0f);
                    if (e instanceof EntityLiving) ((EntityLiving) e).onSpawnWithEgg(null);
                    world.spawnEntityInWorld(e);
                    made++;
                }
                Recorder.log(Js.o().put("kind", "summon").put("name", args[1]).put("count", made).put("day", Recorder.day(world)));
                say(sender, "summoned " + made + " x " + args[1]);
                return;
            }
            default:
                throw new WrongUsageException(USAGE);
        }
    }
}
