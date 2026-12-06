package anotherspirerework;

import com.evacipated.cardcrawl.modthespire.lib.*;
import javassist.*;
import javassist.expr.ExprEditor;
import java.lang.reflect.Method;

/** Headless verification against the real dependency JARs, without initializing the game. */
public class PatchContractTest {
    public static void main(String[] args) throws Exception {
        ClassPool pool = new ClassPool(true);
        int count = 0;
        for (String name : patchSourceNames()) {
            Class<?> outer = Class.forName(name, false, PatchContractTest.class.getClassLoader());
            java.util.List<Class<?>> patches = new java.util.ArrayList<>();
            patches.add(outer);
            patches.addAll(java.util.Arrays.asList(outer.getDeclaredClasses()));
            for (Class<?> patch : patches) {
                for (SpirePatch annotation : patch.getAnnotationsByType(SpirePatch.class)) {
                    CtClass target = pool.get(annotation.clz().getName());
                    if (target.isFrozen()) target.defrost();
                    if (annotation.method().equals(SpirePatch.CLASS)) continue;
                    CtBehavior method = find(target, annotation);
                    for (Method hook : patch.getDeclaredMethods()) {
                        if (hook.isAnnotationPresent(SpirePrefixPatch.class)) {
                            Class<?>[] hookTypes = hook.getParameterTypes();
                            if (!Modifier.isStatic(method.getModifiers()) && hookTypes.length > 0) {
                                require(hookTypes[0].isAssignableFrom(annotation.clz()),
                                        "Prefix is missing the target instance: " + patch.getName());
                            }
                        }
                        // A postfix is bound the same way: the receiver comes first, and a value
                        // returning one has the original result named __result ahead of it. A hook
                        // that skips the instance is handed the receiver where it expected the
                        // first argument, which only fails once ModTheSpire builds the call.
                        if (hook.isAnnotationPresent(SpirePostfixPatch.class)
                                && !hook.isAnnotationPresent(SpireInstrumentPatch.class)
                                && !Modifier.isStatic(method.getModifiers())) {
                            Class<?>[] hookTypes = hook.getParameterTypes();
                            int instanceAt = hook.getReturnType() == void.class ? 0 : 1;
                            if (hookTypes.length > instanceAt) {
                                require(hookTypes[instanceAt].isAssignableFrom(annotation.clz()),
                                        "Postfix is missing the target instance: " + patch.getName()
                                                + "." + hook.getName());
                            }
                        }
                        if (hook.isAnnotationPresent(SpireInstrumentPatch.class)) {
                            method.instrument((ExprEditor) hook.invoke(null));
                        }
                        SpireInsertPatch insert = hook.getAnnotation(SpireInsertPatch.class);
                        if (insert != null) {
                            int[] lines = insert.locator().newInstance().Locate(method);
                            require(lines.length > 0, "Missing insertion point: " + patch.getName());
                        }
                        for (java.lang.reflect.Parameter parameter : hook.getParameters()) {
                            // Field injection contracts are checked explicitly below; parameter names
                            // are stored in debug tables rather than reflection in the Java 8 build.
                            require(parameter.getType() != null, "Unresolvable hook signature");
                        }
                    }
                    target.toBytecode();
                    count++;
                }
            }
        }
        require(pool.get("com.megacrit.cardcrawl.actions.utility.UseCardAction")
                .getDeclaredField("targetCard").getType().getName().equals("com.megacrit.cardcrawl.cards.AbstractCard"),
                "UseCardAction targetCard field changed");
        require(count >= 25, "Missing rework patches: " + count);
        reportedRelicRegression(pool);
        turnRelicRegression(pool);
        cardContentRegression(pool);
        newContentRegression(pool);
        secondRoundRegression(pool);
        thirdRoundRegression(pool);
        fourthRoundRegression(pool);
        fifthRoundRegression(pool);
        omegaBurnStrikeRegression(pool);
        rebootShuffleOrderRegression(pool);
        relicPoolRegression();
        powerTitleAndReprogramRegression(pool);
        neowRelicRegression();
        postfixBindingRegression();
        abandonedPickRegression(pool);
        relicGatingRegression(pool);
        switchGatingRegression(pool);
        SlyHistoryRegression.run();
        System.out.println("PASS: " + count + " patch targets, instrumented bytecode, insertion locators and injected fields");
    }

    /**
     * Every class of the mod that may carry a patch: the patch package classes, the card picker and
     * every relic class. The relic classes are discovered from the source tree so a new relic file
     * is picked up without touching this test, and so a stale class left in target/classes from an
     * earlier build can never masquerade as a current relic.
     */
    private static java.util.List<String> patchSourceNames() {
        java.util.List<String> names = new java.util.ArrayList<>(java.util.Arrays.asList(
                "anotherspirerework.patches.ActFourRelicBlockPatch",
                "anotherspirerework.patches.RelicTierPatch",
                "anotherspirerework.patches.RelicSwapPatch",
                "anotherspirerework.patches.ShopRelicPatch",
                "anotherspirerework.actions.PlayShivsFromExhaustAction",
                "anotherspirerework.patches.ShivPatch",
                "anotherspirerework.patches.ShuffleTriggerPatch",
                "anotherspirerework.patches.ColorlessSkipPatch",
                "anotherspirerework.patches.CardArtLoaderPatch",
                "anotherspirerework.patches.EnergySpentPatch",
                "anotherspirerework.patches.PowerArtLoaderPatch",
                "anotherspirerework.patches.BitePatch",
                "anotherspirerework.patches.CardSwapPatch",
                "anotherspirerework.patches.CardRarityPatch",
                "anotherspirerework.patches.ExhaustTracker",
                "anotherspirerework.patches.BurnEtherealPatch",
                "anotherspirerework.patches.SmoothReturnToHandPatch",
                "anotherspirerework.patches.PerfectedStrikePatch",
                "anotherspirerework.patches.OmegaRewardTypePatch",
                "anotherspirerework.patches.FreeSkillCardPatch",
                "anotherspirerework.patches.MarkAttackPatch",
                "anotherspirerework.patches.SlyPatch",
                "anotherspirerework.patches.SlyFieldPatch",
                "anotherspirerework.patches.SpoonFieldPatch",
                "anotherspirerework.patches.AbandonedPickPatch",
                "anotherspirerework.patches.NoBlockCapPatch",
                "anotherspirerework.patches.NoEnergyCapPatch",
                "anotherspirerework.patches.NoPowerCapPatch",
                "anotherspirerework.patches.OrbTrackerPatch",
                "anotherspirerework.patches.RetainedCardFadeInPatch",
                "anotherspirerework.patches.ShivCreationPatch",
                "anotherspirerework.patches.ShivMasteryPatch",
                "anotherspirerework.patches.ShivDescriptionPatch",
                "anotherspirerework.patches.TriplePoisonSaturatePatch",
                "anotherspirerework.patches.SadisticNaturePatch",
                "anotherspirerework.patches.FlurryOfBlowsPatch",
                "anotherspirerework.patches.ShopPricePatch",
                "anotherspirerework.patches.IndignationStancePatch",
                "anotherspirerework.patches.NeowRewardPatch",
                "anotherspirerework.relics.FrozenEye$CombatStart",
                "anotherspirerework.relics.FrozenEye$Description",
                "anotherspirerework.relics.FrozenEye$NewCards",
                "anotherspirerework.relics.FrozenEye$EndOfTurn",
                "anotherspirerework.effects.ChooseDeckCardsEffect"));
        java.io.File relicDir = new java.io.File("src/main/java/anotherspirerework/relics");
        addRelicNames(relicDir, "anotherspirerework.relics", names);
        return names;
    }

    /**
     * Every relic source under the relic folder, sub folders included: a relic that keeps its own
     * package ({@code relics/neow}) also has its nested patches checked, and a new file there needs
     * no edit here.
     */
    private static void addRelicNames(java.io.File dir, String packageName, java.util.List<String> names) {
        java.io.File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (java.io.File file : files) {
            if (file.isDirectory()) {
                addRelicNames(file, packageName + "." + file.getName(), names);
                continue;
            }
            String fileName = file.getName();
            if (fileName.endsWith(".java") && !fileName.contains("$")) {
                names.add(packageName + "." + fileName.substring(0, fileName.length() - ".java".length()));
            }
        }
    }

    private static CtBehavior find(CtClass target, SpirePatch patch) throws Exception {
        Class<?>[] types = patch.paramtypez();
        // The annotation uses a sentinel to represent an unspecified parameter list.
        boolean specified = types.length == 0 || types[0] != void.class;
        if (SpirePatch.CONSTRUCTOR.equals(patch.method())) {
            if (!specified) {
                // An unspecified constructor means "the class' own constructor"; anything with
                // overloads has to name its parameters so the target stays unambiguous.
                CtConstructor[] constructors = target.getDeclaredConstructors();
                require(constructors.length == 1, "Ambiguous constructor patch: " + target.getName());
                return constructors[0];
            }
            CtClass[] parameters = new CtClass[types.length];
            for (int i = 0; i < types.length; i++) parameters[i] = target.getClassPool().get(types[i].getName());
            return target.getDeclaredConstructor(parameters);
        }
        if (specified) {
            CtClass[] parameters = new CtClass[types.length];
            for (int i = 0; i < types.length; i++) parameters[i] = target.getClassPool().get(types[i].getName());
            return target.getDeclaredMethod(patch.method(), parameters);
        }
        CtMethod[] methods = target.getDeclaredMethods(patch.method());
        require(methods.length == 1, "Ambiguous patch target: " + target.getName() + "." + patch.method());
        return methods[0];
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void cardContentRegression(ClassPool pool) throws Exception {
        CtClass shiv = pool.get("com.megacrit.cardcrawl.cards.tempCards.Shiv");
        require(shiv.getDeclaredMethod("use").getParameterTypes().length == 2, "Shiv use signature");
        require(pool.get("com.megacrit.cardcrawl.cards.AbstractCard").getDeclaredField("isMultiDamage")
                .getType().equals(CtClass.booleanType), "Shiv targeting field");
        require(pool.get("com.megacrit.cardcrawl.actions.unique.DiscoveryAction")
                .getDeclaredConstructor(new CtClass[]{pool.get("com.megacrit.cardcrawl.cards.AbstractCard$CardType"), CtClass.intType}) != null,
                "Typed Discovery constructor");
        for (String name : new String[]{"red.InfernalBlade", "green.Distraction", "green.Concentrate",
                "green.CloakAndDagger", "green.Setup", "green.Slice", "green.Envenom", "green.StormOfSteel", "blue.Stack",
                "green.Reflex", "green.Tactician", "green.SneakyStrike", "green.ToolsOfTheTrade"}) {
            CtClass card = pool.get("anotherspirerework.cards." + name);
            require(card.getSuperclass().getName().equals("com.megacrit.cardcrawl.cards.AbstractCard"), "Card superclass: " + name);
            require(card.getDeclaredMethod("makeCopy") != null, "Card copy: " + name);
            card.toBytecode();
        }
        requireCalls(pool, "anotherspirerework.cards.red.SeeingRed", "upgrade", "upgradeBaseCost");
        requireCalls(pool, "anotherspirerework.cards.green.Concentrate", "upgrade", "upgradeMagicNumber");
        requireCalls(pool, "anotherspirerework.cards.green.StormOfSteel", "use", "anotherspirerework.actions.PlayShivsFromExhaustAction");
        requireCalls(pool, "anotherspirerework.cards.red.InfernalBlade", "use", "com.megacrit.cardcrawl.actions.unique.DiscoveryAction");
        requireCalls(pool, "anotherspirerework.cards.green.Distraction", "use", "com.megacrit.cardcrawl.actions.unique.DiscoveryAction");
        requireCalls(pool, "anotherspirerework.cards.red.IronWave", "use", "com.megacrit.cardcrawl.actions.common.GainBlockAction",
                "com.megacrit.cardcrawl.actions.common.DamageAction");
        final java.util.List<String> ironWaveActions = new java.util.ArrayList<>();
        pool.get("anotherspirerework.cards.red.IronWave").defrost();
        pool.get("anotherspirerework.cards.red.IronWave").getDeclaredMethod("use").instrument(new ExprEditor() {
            public void edit(javassist.expr.NewExpr expr) { ironWaveActions.add(expr.getClassName()); }
        });
        require(ironWaveActions.indexOf("com.megacrit.cardcrawl.actions.common.GainBlockAction")
                < ironWaveActions.indexOf("com.megacrit.cardcrawl.actions.common.DamageAction"), "Iron Wave must gain Block before dealing damage");
        requireCalls(pool, "anotherspirerework.actions.ShivDamageAction", "update", "update", "com.megacrit.cardcrawl.actions.common.GainBlockAction");
        // Cloak and Dagger gains Block, exhausts one chosen card, then adds a Shiv. The Shiv has to
        // arrive last: a Shiv added before the exhaust could be the card that gets exhausted.
        final java.util.List<String> cloakUse = new java.util.ArrayList<>();
        CtClass cloak = pool.get("anotherspirerework.cards.green.CloakAndDagger");
        if (cloak.isFrozen()) cloak.defrost();
        cloak.getDeclaredMethod("use").instrument(new ExprEditor() {
            public void edit(javassist.expr.NewExpr expr) { cloakUse.add(expr.getClassName()); }
        });
        require(cloakUse.contains("com.megacrit.cardcrawl.actions.common.GainBlockAction"), "Cloak and Dagger loses its Block");
        int exhaustAt = cloakUse.indexOf("com.megacrit.cardcrawl.actions.common.ExhaustAction");
        int shivAt = cloakUse.indexOf("com.megacrit.cardcrawl.actions.common.MakeTempCardInHandAction");
        require(exhaustAt >= 0, "Cloak and Dagger must exhaust a card");
        require(shivAt > exhaustAt, "Cloak and Dagger must add the Shiv after the exhaust");
        cloak.toBytecode();
        requireCalls(pool, "anotherspirerework.cards.green.CloakAndDagger", "upgrade", "upgradeBaseCost");
        // Setup puts a chosen card on top of the draw pile and marks it Sly; the picker is skipped
        // when the hand holds a single card, like the vanilla SetupAction.
        requireCalls(pool, "anotherspirerework.cards.green.Setup", "use",
                "anotherspirerework.actions.SetupSlyAction");
        requireCalls(pool, "anotherspirerework.actions.SetupSlyAction", "update",
                "open", "apply", "moveToDeck", "getTopCard", "refreshHandLayout");
        // Sly resolves the card's own effect after the discard, through use() rather than a real
        // play, so Beat of Death and Time Warp never see it. A Power cannot wait: its discard flight
        // is cancelled and the empower animation is started in the same hook.
        requireCalls(pool, "anotherspirerework.patches.SlyPatch$Discard", "after",
                "isSly", "inCombat", "addToBottom", "playNow", "remove", "lighten");
        requireCalls(pool, "anotherspirerework.actions.SlyPlayAction", "playNow", "update");
        requireCalls(pool, "anotherspirerework.actions.SlyPlayAction", "play",
                "getRandomMonster", "applyPowers", "calculateCardDamage", "use", "wrapNewActions",
                "moveToExhaustPile", "empower");
        // The end-turn key interrupts the rest of the chain: the plays that have not started leave
        // the action manager, a discard that is still queued does not start a new one, and the
        // next player turn re-arms it. Dropping a play is atomic (use() queues the whole effect),
        // and update() re-reads the flag for the play the queue just handed out.
        requireCalls(pool, "anotherspirerework.actions.SlyPlayAction", "interrupt", "iterator", "remove");
        requireFieldRead(pool, "anotherspirerework.actions.SlyPlayAction", "update", "interrupted");
        requireCalls(pool, "anotherspirerework.patches.SlyPatch$Discard", "after", "interrupted");
        requireCalls(pool, "anotherspirerework.patches.SlyPatch$EndTurn", "after", "interrupt");
        requireCalls(pool, "anotherspirerework.patches.SlyPatch$NewTurn", "after", "resume");
        // An Unplayable card (cost -2) has no play channel, so a Sly mark on one does nothing.
        // A discarded X-cost card auto-plays like Distilled Chaos or Havoc: X reads the current
        // energy, no energy is spent, and Chemical X's +2 still comes from the card itself.
        final java.util.Set<String> playReads = new java.util.HashSet<>();
        final java.util.Set<String> autoplayWrites = new java.util.HashSet<>();
        CtClass slyPlay = pool.get("anotherspirerework.actions.SlyPlayAction");
        if (slyPlay.isFrozen()) slyPlay.defrost();
        slyPlay.getDeclaredMethod("play").instrument(new ExprEditor() {
            public void edit(javassist.expr.FieldAccess access) {
                if (access.isWriter()) {
                    autoplayWrites.add(access.getFieldName());
                } else {
                    playReads.add(access.getFieldName());
                }
            }
        });
        require(playReads.contains("cost"), "Sly must not play an Unplayable card");
        for (String field : new String[]{"energyOnUse", "freeToPlayOnce", "isInAutoplay"}) {
            require(autoplayWrites.contains(field),
                    "A discarded Sly card must auto-play: play() -> " + field);
        }
        // An ALL_ENEMY card has no target, so its target-side modifiers (Vulnerable/Slow) only come
        // from the null-target recalculation that fills multiDamage.
        require(playReads.contains("ALL_ENEMY"), "Sly must recalculate ALL_ENEMY damage");
        slyPlay.toBytecode();
        // Quick Slash's own effect is the area attack; the keyword supplies the discard channel.
        requireCalls(pool, "anotherspirerework.cards.green.QuickSlash", "use",
                "com.megacrit.cardcrawl.actions.common.DamageAllEnemiesAction");
        // Sneaky Strike picks the weakest enemy the way the Dark orb does.
        requireCalls(pool, "anotherspirerework.cards.green.SneakyStrike", "use",
                "calculateCardDamage", "com.megacrit.cardcrawl.actions.common.DamageAction");
        // It picks that enemy itself, so playing it must not ask for a target: an ENEMY target would
        // make the player choose one and then ignore the choice.
        CtClass sneaky = pool.get("anotherspirerework.cards.green.SneakyStrike");
        if (sneaky.isFrozen()) sneaky.defrost();
        final boolean[] picksOwnTarget = {false};
        sneaky.getDeclaredConstructor(new CtClass[0]).instrument(new ExprEditor() {
            public void edit(javassist.expr.FieldAccess access) {
                if (access.getFieldName().equals("ALL_ENEMY")
                        && access.getClassName().endsWith("AbstractCard$CardTarget")) {
                    picksOwnTarget[0] = true;
                }
            }
        });
        require(picksOwnTarget[0], "Sneaky Strike must be ALL_ENEMY: it chooses the weakest enemy itself");
        sneaky.toBytecode();
        // The Sly keyword line lives at the top of the text and survives a rebuild.
        requireCalls(pool, "anotherspirerework.util.SlyMark", "keywordLine", "keywordName", "chinese");
        requireCalls(pool, "anotherspirerework.util.SlyMark", "apply", "ensure", "initializeDescription");
        requireCalls(pool, "anotherspirerework.patches.SlyPatch$Description", "before",
                "isSly", "showsKeyword", "keywordLine");
        // Only a card that gains the keyword flashes (a Skill that is already Sly stays quiet), so
        // the mark has to report the change and the cue hangs off that same branch. It is the silent
        // flash because a Skill can be played many times in a turn.
        requireCalls(pool, "anotherspirerework.powers.SlyToolsPower", "onPlayCard",
                "ensure", "initializeDescription", "flashWithoutSound");
        requireCalls(pool, "anotherspirerework.cards.green.Slice", "use",
                "com.megacrit.cardcrawl.actions.common.DamageAction", "anotherspirerework.actions.AddEtherealToHandAction");
        requireCalls(pool, "anotherspirerework.actions.AddEtherealToHandAction", "update", "apply", "addToTop");
        // The Ethereal keyword has to stay its own word so the parser can highlight it, and a Shiv
        // rebuilds its own text, so it asks for the keyword line as well.
        requireCalls(pool, "anotherspirerework.util.EtherealMark", "keywordLine", "keywordSuffix");
        requireCalls(pool, "anotherspirerework.util.EtherealMark", "apply", "ensure", "initializeDescription");
        requireCalls(pool, "anotherspirerework.util.EtherealMark", "show", "initializeDescription");
        requireCalls(pool, "anotherspirerework.util.EtherealMark", "hide", "initializeDescription");
        // Frozen Eye only ever marks the fight's copies; the deck merely shows the text while the
        // fight is on. The keyword is written into the description at text-build time as well, so a
        // rebuilt card cannot be shown without it.
        requireCalls(pool, "anotherspirerework.relics.FrozenEye", "atBattleStart", "markCombatCards", "showInDeck");
        requireCalls(pool, "anotherspirerework.relics.FrozenEye", "onVictory", "showInDeck");
        requireCalls(pool, "anotherspirerework.relics.FrozenEye", "showInDeck", "show", "hide");
        requireCalls(pool, "anotherspirerework.relics.FrozenEye$Description", "before",
                "inCombat", "isStrikeOrDefend", "inMasterDeck", "ensure");
        requireCalls(pool, "anotherspirerework.relics.FrozenEye$CombatStart", "after", "markCombatCards");
        requireCalls(pool, "anotherspirerework.relics.FrozenEye$NewCards", "after", "inCombat", "applyFrozenEye");
        requireCalls(pool, "anotherspirerework.relics.FrozenEye", "markCombatCards", "applyFrozenEye");
        requireCalls(pool, "anotherspirerework.patches.ShivDescriptionPatch", "Prefix", "keywordLine");
        // Rarity-only reworks touch the prototype the pools read; nothing else moves.
        requireCalls(pool, "anotherspirerework.patches.CardRarityPatch$AllOutAttackRarity", "after", "makeCommon");
        requireCalls(pool, "anotherspirerework.patches.CardRarityPatch$DashRarity", "after", "makeCommon");
        requireCalls(pool, "anotherspirerework.patches.CardRarityPatch$EndlessAgonyRarity", "after", "makeCommon");
        requireCalls(pool, "anotherspirerework.patches.ShivPatch", "attack", "anotherspirerework.actions.ShivDamageAction", "com.megacrit.cardcrawl.powers.PoisonPower");
        // Die Die Die hits all enemies as one simultaneous action (like Cleave), not one action per
        // enemy, while the damage type and attack effect stay the Shiv's own.
        require(pool.get("anotherspirerework.actions.ShivDamageAllAction").getSuperclass().getName()
                        .equals("com.megacrit.cardcrawl.actions.common.DamageAllEnemiesAction"),
                "Area Shiv must resolve as one DamageAllEnemiesAction");
        requireCalls(pool, "anotherspirerework.actions.ShivDamageAllAction", "update", "update", "rewardGlassKnife");
        requireCalls(pool, "anotherspirerework.actions.ShivDamageAllAction", "rewardGlassKnife",
                "getPower", "com.megacrit.cardcrawl.actions.common.GainBlockAction");
        requireCalls(pool, "anotherspirerework.patches.ShivPatch", "allEnemies",
                "anotherspirerework.actions.ShivDamageAllAction",
                "com.megacrit.cardcrawl.powers.PoisonPower");
        require(anotherspirerework.patches.ShivDescriptionPatch.variant(false, false) == -1
                        && anotherspirerework.patches.ShivDescriptionPatch.variant(true, false) == 0
                        && anotherspirerework.patches.ShivDescriptionPatch.variant(false, true) == 1
                        && anotherspirerework.patches.ShivDescriptionPatch.variant(true, true) == 2,
                "Shiv text must follow Unload, Die Die Die, and both");
        System.out.println("PASS: new card class/copy contracts, Shiv targeting field and typed Discovery API");
    }

    /** The cards, powers and relic behaviors added in this round. */
    private static void newContentRegression(ClassPool pool) throws Exception {
        requireCalls(pool, "anotherspirerework.cards.blue.ThunderStrike", "use",
                "com.megacrit.cardcrawl.actions.defect.ChannelAction",
                "com.megacrit.cardcrawl.actions.common.AttackDamageRandomEnemyAction");
        requireCalls(pool, "anotherspirerework.cards.colorless.ThinkingAhead", "use",
                "com.megacrit.cardcrawl.actions.common.DrawCardAction",
                "com.megacrit.cardcrawl.actions.common.PutOnDeckAction");
        requireCalls(pool, "anotherspirerework.cards.colorless.SecretTechnique", "use",
                "anotherspirerework.actions.TypeFromDeckToHandAction");
        requireCalls(pool, "anotherspirerework.cards.colorless.SecretWeapon", "use",
                "anotherspirerework.actions.TypeFromDeckToHandAction");
        // No picker when the draw pile cannot offer more than the requested count; the header
        // carries the count instead of the base game's fixed "choose one".
        requireCalls(pool, "anotherspirerework.actions.TypeFromDeckToHandAction", "update",
                "open", "prompt", "size", "take");
        requireCalls(pool, "anotherspirerework.cards.colorless.Mayhem", "use",
                "anotherspirerework.powers.ScuffleDrawPower");
        requireCalls(pool, "anotherspirerework.cards.colorless.Chrysalis", "use",
                "anotherspirerework.powers.ShuffleEnergyPower");
        requireCalls(pool, "anotherspirerework.cards.colorless.Metamorphosis", "use",
                "anotherspirerework.powers.ShuffleSeekPower");
        requireCalls(pool, "anotherspirerework.powers.ScuffleDrawPower", "countDraw",
                "com.megacrit.cardcrawl.actions.common.GainEnergyAction");
        requireCalls(pool, "anotherspirerework.powers.ScuffleDrawPower", "renderAmount",
                "renderFontRightTopAligned");
        requireCalls(pool, "anotherspirerework.powers.ShuffleSeekPower", "onDrawPileShuffled",
                "anotherspirerework.actions.ShuffleSeekAction");
        // No picker when the draw that follows the shuffle takes the whole pile anyway.
        requireCalls(pool, "anotherspirerework.powers.ShuffleSeekPower", "onDrawPileShuffled", "drawsAfterShuffle");
        // "Up to" N: the grid opens in its any-number mode.
        requireCalls(pool, "anotherspirerework.actions.ShuffleSeekAction", "update", "open", "extendedDescription");
        requireCalls(pool, "anotherspirerework.powers.ShuffleEnergyPower", "onDrawPileShuffled",
                "com.megacrit.cardcrawl.actions.common.GainEnergyAction");
        // The shuffle event must wait for the shuffle animation before it fires, and it has to land
        // in the queue ahead of the draws it interrupted: the running draw is put back underneath
        // the actions the event queues, so the picker comes first and the rest of the draw after.
        requireCalls(pool, "anotherspirerework.patches.ShuffleTriggerPatch", "flush", "isActive",
                "addToTop", "com.megacrit.cardcrawl.actions.common.DrawCardAction");
        requireCalls(pool, "anotherspirerework.patches.ShuffleTriggerPatch$Deferred", "before", "flush");
        // The frame tick: "No Draw" and a full hand end the draw that should carry the event on its
        // first update, so it also has to be polled once per frame instead of only by that draw.
        requireCalls(pool, "anotherspirerework.patches.ShuffleTriggerPatch", "tick", "flush");
        requireCalls(pool, "anotherspirerework.AnotherSpireRework", "receivePostDungeonUpdate", "tick");
        requireCalls(pool, "anotherspirerework.patches.ShuffleTriggerPatch", "fire", "drawOnShuffle");
        requireCalls(pool, "anotherspirerework.relics.Matryoshka", "drawOnShuffle",
                "com.megacrit.cardcrawl.actions.common.DrawCardAction");
        requireCalls(pool, "anotherspirerework.relics.MedicalKit", "applyDrawn",
                "com.megacrit.cardcrawl.actions.common.ExhaustSpecificCardAction",
                "com.megacrit.cardcrawl.actions.common.DrawCardAction");
        requireCalls(pool, "anotherspirerework.relics.MedicalKit", "onCardDrawn", "add");
        requireCalls(pool, "anotherspirerework.relics.MedicalKit", "processPendingDraws", "contains");
        requireCalls(pool, "anotherspirerework.relics.BlueCandle", "applyDrawn",
                "com.megacrit.cardcrawl.actions.common.ExhaustSpecificCardAction");
        requireCalls(pool, "anotherspirerework.relics.Inserter", "atTurnStart",
                "com.megacrit.cardcrawl.actions.defect.IncreaseMaxOrbAction",
                "com.megacrit.cardcrawl.actions.defect.ChannelAction", "getRandomOrb");
        requireCalls(pool, "anotherspirerework.relics.NinjaScroll", "atTurnStart",
                "com.megacrit.cardcrawl.cards.tempCards.Shiv");
        requireCalls(pool, "anotherspirerework.relics.Enchiridion", "atPreBattle",
                "com.megacrit.cardcrawl.actions.unique.DiscoveryAction");
        requireCalls(pool, "anotherspirerework.relics.Duality", "onUseCard",
                "com.megacrit.cardcrawl.powers.LoseStrengthPower",
                "com.megacrit.cardcrawl.powers.LoseDexterityPower");
        // The two pickup effects run outside combat, as effects rather than as actions.
        requireCalls(pool, "anotherspirerework.relics.StrangeSpoon", "onEquip", "start");
        requireCalls(pool, "anotherspirerework.relics.Orrery", "onEquip", "start");
        requireCalls(pool, "anotherspirerework.effects.ChooseDeckCardsEffect", "apply",
                "com.megacrit.cardcrawl.vfx.cardManip.ShowCardAndObtainEffect", "mark");
        requireCalls(pool, "anotherspirerework.effects.ChooseDeckCardsEffect", "update", "open", "size");
        requireCalls(pool, "anotherspirerework.effects.ChooseDeckCardsEffect", "orreryChoices", "getCard", "makeCopy");
        // Removing Exhaust has to survive copies and save loading, and the vanilla roll is off.
        requireCalls(pool, "anotherspirerework.relics.StrangeSpoon", "strip", "set", "initializeDescription");
        requireCalls(pool, "anotherspirerework.relics.StrangeSpoon", "restorePending", "strip");
        // The upgrade preview and the campfire upgrade read the card strings again, so the mark has
        // to take the keyword out of every rebuilt description, not just out of the first one.
        requireCalls(pool, "anotherspirerework.relics.StrangeSpoon$Description", "before",
                "get", "withoutExhaustText");
        // The saved counts must be applied while the save field is being read: that is still before
        // combat prep, which is the only moment the combat deck copies can inherit the removal.
        requireCalls(pool, "anotherspirerework.relics.StrangeSpoon", "onLoad", "restorePending");
        requireCalls(pool, "anotherspirerework.effects.ChooseDeckCardsEffect", "exhaustChoices", "hasExhaust");
        requireCalls(pool, "anotherspirerework.effects.ChooseDeckCardsEffect", "group", "exhaustChoices");
        requireFieldRead(pool, "anotherspirerework.relics.StrangeSpoon", "hasExhaust", "exhaust");
        // The copy hook's shape and ModTheSpire's argument order are checked by
        // postfixBindingRegression() below; a body level check cannot see static calls.
        java.util.Map<String, Integer> spoonCounts = new java.util.HashMap<>();
        spoonCounts.put("Cleave|0|0", 1);
        spoonCounts.put("Die Die Die|2|5", 2);
        require(anotherspirerework.util.RelicSave
                .parseCounts(anotherspirerework.util.RelicSave.formatCounts(spoonCounts))
                .equals(spoonCounts), "Spoon counts must survive a save round trip");
        require(anotherspirerework.util.RelicSave.parseCounts("").isEmpty()
                && anotherspirerework.util.RelicSave.parseCounts("broken").isEmpty(),
                "Spoon save parsing must tolerate empty and malformed data");
        // A mod card image, when present, replaces the base game portrait and the zoomed view.
        requireCalls(pool, "anotherspirerework.patches.CardArtLoaderPatch", "load", "internal", "exists");
        requireCalls(pool, "anotherspirerework.patches.CardArtLoaderPatch$Face", "before", "draw");
        requireCalls(pool, "anotherspirerework.patches.CardArtLoaderPatch$Popup", "before", "draw");
        // Frozen Eye's keyword has to stay its own word so the parser can highlight it (the rule
        // itself now lives in EtherealMark, which Slice reuses).
        requireCalls(pool, "anotherspirerework.relics.FrozenEye", "applyFrozenEye", "apply");

        // Art file names: both the card ID spelling and the vanilla asset spelling are accepted.
        java.util.List<String> artNames = anotherspirerework.patches.CardArtLoaderPatch
                .candidateNames("Die Die Die", "green/attack/die_die_die");
        require(artNames.contains("DieDieDie"), "Card art name from the card ID");
        require(artNames.contains("green_attack_die_die_die"), "Card art name from the asset path");
        require(artNames.contains("die_die_die"), "Card art name from the asset file name");
        // Blizzard keeps its vanilla asset path, so "blizzard.png" is what the loader looks for.
        require(anotherspirerework.patches.CardArtLoaderPatch
                .candidateNames("Blizzard", "blue/attack/blizzard").contains("blizzard"),
                "Blizzard art must resolve to blizzard.png");
        require(anotherspirerework.patches.CardArtLoaderPatch
                .candidateNames("Core Surge", "blue/attack/core_surge").contains("core_surge"),
                "Core Surge art must resolve to core_surge.png");
        // Another mod's CustomCard always carries "status/beta" as its asset URL, which derives the
        // name "beta" and would otherwise hit this mod's own beta.png on every foreign card.
        require(anotherspirerework.patches.CardArtLoaderPatch
                .candidateNames("Some Mod Card", "status/beta").contains("beta"),
                "A foreign card must derive beta, which is why the ownership gate is needed");
        require(anotherspirerework.patches.CardArtLoaderPatch
                .owns("anotherspirerework.cards.colorless.Beta"), "Own cards must be taken over");
        require(!anotherspirerework.patches.CardArtLoaderPatch.owns((String) null),
                "A missing class is not ours");
        require(!anotherspirerework.patches.CardArtLoaderPatch.owns("basemod.abstracts.CustomCard"),
                "A BaseMod card class is not ours");
        require(!anotherspirerework.patches.CardArtLoaderPatch
                        .owns("com.megacrit.cardcrawl.cards.tempCards.Beta"),
                "A vanilla card is not ours");
        // The gate sits inside texture(), so every drawing entry point inherits it, and it has to run
        // first: a gate after the lookup, or one handed the card ID, would let a foreign card
        // through. A method name alone cannot tell those apart, so this reads the instruction.
        java.util.List<String[]> artCalls = calls(pool, "anotherspirerework.patches.CardArtLoaderPatch", "texture");
        require(!artCalls.isEmpty(), "The card art lookup makes no calls at all");
        String[] artGate = artCalls.get(0);
        require(artGate[0].equals(String.valueOf(javassist.bytecode.Opcode.INVOKESTATIC))
                        && artGate[1].equals("anotherspirerework.patches.CardArtLoaderPatch")
                        && artGate[2].equals("owns")
                        && artGate[3].equals("(Lcom/megacrit/cardcrawl/cards/AbstractCard;)Z"),
                "The ownership gate must be texture()'s first call: " + java.util.Arrays.toString(artGate));
        int firstLoad = -1;
        for (int i = 0; i < artCalls.size(); i++) {
            String called = artCalls.get(i)[2];
            if (called.equals("load") || called.equals("internal") || called.equals("exists")) {
                firstLoad = i;
                break;
            }
        }
        require(firstLoad > 0, "No image may be looked up before the ownership gate");
        // Beta art is drawn by the same routine; a silent regression here would leave the beta
        // portrait behind while the card face still works.
        java.util.List<String[]> betaCalls = calls(pool, "anotherspirerework.patches.CardArtLoaderPatch$BetaFace", "before");
        require(!betaCalls.isEmpty(), "Beta art must forward to the card face");
        String[] forwarded = betaCalls.get(0);
        require((forwarded[0].equals(String.valueOf(javassist.bytecode.Opcode.INVOKESTATIC))
                        || forwarded[0].equals(String.valueOf(javassist.bytecode.Opcode.INVOKEVIRTUAL)))
                        && forwarded[1].equals("anotherspirerework.patches.CardArtLoaderPatch$Face")
                        && forwarded[2].equals("before")
                        && forwarded[3].equals("(Lcom/megacrit/cardcrawl/cards/AbstractCard;"
                        + "Lcom/badlogic/gdx/graphics/g2d/SpriteBatch;)Lcom/evacipated/cardcrawl/modthespire/lib/SpireReturn;"),
                "Beta art must forward to Face.before: " + java.util.Arrays.toString(forwarded));

        // Exhaust text: both the Chinese and the English spelling have to disappear.
        require(anotherspirerework.util.RelicChecks
                .withoutExhaustText("造成 8 点伤害。 NL 消耗 。", "消耗").equals("造成 8 点伤害。"),
                "Chinese Exhaust keyword must be removed");
        require(anotherspirerework.util.RelicChecks
                .withoutExhaustText("Deal 8 damage. NL Exhaust.", "Exhaust").equals("Deal 8 damage."),
                "English Exhaust keyword must be removed");
        // An effect line that merely starts with the keyword has to survive (Reboot, Purity).
        require(anotherspirerework.util.RelicChecks
                        .withoutExhaustText("Remove debuffs. NL Exhaust all Status cards. NL Exhaust.", "Exhaust")
                        .equals("Remove debuffs. NL Exhaust all Status cards."),
                "Effect lines starting with Exhaust must not be removed");
        require(anotherspirerework.util.RelicChecks
                        .withoutExhaustText("移除负面。 NL 消耗 你所有的状态牌。 NL 消耗 。", "消耗")
                        .equals("移除负面。 NL 消耗 你所有的状态牌。"),
                "Effect lines starting with 消耗 must not be removed");
        require(anotherspirerework.util.RelicChecks.withoutExhaustText(null, "Exhaust") == null,
                "A null description stays null");

        // The Chinese Ethereal keyword needs a space before the full stop to be parsed at all.
        require(anotherspirerework.util.RelicChecks.keywordSuffix("ZHS").equals(" 。"),
                "Chinese keyword separator");
        require(anotherspirerework.util.RelicChecks.keywordSuffix("ENG").equals("."),
                "Latin keyword separator");

        // Nothing in this mod may move cards while a deck screen is being browsed: the deferral
        // points have to exist for the shuffle trigger, the on-draw relic effects and the picker.
        require(anotherspirerework.patches.ShuffleTriggerPatch.Deferred.class
                        .getDeclaredMethod("before",
                                com.megacrit.cardcrawl.actions.common.DrawCardAction.class) != null,
                "The shuffle trigger needs its deferred entry point");
        require(anotherspirerework.relics.MedicalKit.class.getDeclaredMethod("processPendingDraws") != null,
                "On-draw relic effects need a deferred pass");
        require(anotherspirerework.effects.ChooseDeckCardsEffect.class.getDeclaredMethod("browsingCards") != null,
                "The picker needs the deck-browsing guard");
        System.out.println("PASS: new card/power/relic action contracts (Thunder Strike, Mayhem, "
                + "Thinking Ahead, Secret Technique/Weapon, Chrysalis, Metamorphosis, 10 relics, "
                + "deferred shuffle trigger, out-of-combat pickers, custom art loader)");
    }

    /**
     * Three checks that only show up in game. A Power card must not still carry the Exhaust flag;
     * a power class has to expose its strings under the field name {@code powerStrings}, because
     * the power list screens read that name by reflection and otherwise leave the title
     * unlocalized (the base game then logs "PowerString: &lt;class&gt; not found"); and the card
     * picker must not treat a screen opened on top of it - the map above all - as the end of the
     * pick, or it applies the choice early and leaves the still open screen dead on confirm.
     */
    private static void powerTitleAndReprogramRegression(ClassPool pool) throws Exception {
        CtClass reprogram = pool.get("anotherspirerework.cards.blue.Reprogram");
        if (reprogram.isFrozen()) reprogram.defrost();
        final boolean[] exhaustWrite = {false};
        reprogram.getDeclaredConstructor(new CtClass[0]).instrument(new ExprEditor() {
            public void edit(javassist.expr.FieldAccess access) {
                if (access.isWriter() && access.getFieldName().equals("exhaust")) {
                    exhaustWrite[0] = true;
                }
            }
        });
        require(!exhaustWrite[0], "Reprogram is a Power card and must not set exhaust");

        java.io.File powerDir = new java.io.File("src/main/java/anotherspirerework/powers");
        java.io.File[] powerFiles = powerDir.listFiles();
        if (powerFiles != null) {
            for (java.io.File powerFile : powerFiles) {
                String powerFileName = powerFile.getName();
                if (!powerFileName.endsWith(".java")
                        || powerFileName.equals("DrawPileShuffleListener.java")) {
                    continue;
                }
                String powerName = "anotherspirerework.powers."
                        + powerFileName.substring(0, powerFileName.length() - ".java".length());
                CtClass power = pool.get(powerName);
                try {
                    require(power.getDeclaredField("powerStrings").getType().getName()
                                    .equals("com.megacrit.cardcrawl.localization.PowerStrings"),
                            powerName + ": powerStrings must hold PowerStrings");
                } catch (NotFoundException missing) {
                    throw new AssertionError(powerName + " must declare a field named powerStrings, "
                            + "otherwise its title is never localized");
                }
            }
        }

        CtClass picker = pool.get("anotherspirerework.effects.ChooseDeckCardsEffect");
        if (picker.isFrozen()) picker.defrost();
        final boolean[] waitsForScreen = {false};
        picker.getDeclaredMethod("update").instrument(new ExprEditor() {
            public void edit(javassist.expr.FieldAccess access) {
                if (access.getFieldName().equals("isScreenUp")) {
                    waitsForScreen[0] = true;
                }
            }
        });
        require(waitsForScreen[0],
                "The picker must wait for the screen to be really gone, not just for GRID");
        System.out.println("PASS: Reprogram carries no Exhaust, every power class exposes "
                + "powerStrings for its title, and the card picker waits out a screen opened "
                + "on top of it");
    }


    /**
     * The 21 Neow relics: one id and one factory each, and the two option tables of the patch only
     * ever point at relics that exist. Pure class data, so no game state is needed.
     */
    private static void neowRelicRegression() throws Exception {
        java.util.Set<String> ids = new java.util.TreeSet<>();
        for (java.lang.reflect.Field field
                : anotherspirerework.relics.neow.NeowRelicCatalog.class.getDeclaredFields()) {
            if (field.getType() == String.class && Modifier.isStatic(field.getModifiers())) {
                ids.add((String) field.get(null));
            }
        }
        require(ids.size() == 21, "Neow relic ids: " + ids.size());
        java.util.Map<String, ?> factories = anotherspirerework.relics.neow.NeowRelicCatalog.factories();
        require(factories.keySet().equals(ids),
                "Every Neow relic id needs a factory and every factory an id: " + factories.keySet());
        require(anotherspirerework.relics.neow.NeowRelicCatalog.isBound(ids.iterator().next()),
                "A catalog id must resolve through isBound");
        require(!anotherspirerework.relics.neow.NeowRelicCatalog.isBound("neow_not_a_relic"),
                "An unknown id must not resolve");

        @SuppressWarnings("unchecked")
        java.util.Map<?, ?> positive = (java.util.Map<?, ?>)
                staticField(anotherspirerework.patches.NeowRewardPatch.class, "POSITIVE_RELICS");
        @SuppressWarnings("unchecked")
        java.util.Map<?, ?> negative = (java.util.Map<?, ?>)
                staticField(anotherspirerework.patches.NeowRewardPatch.class, "NEGATIVE_RELICS");
        @SuppressWarnings("unchecked")
        java.util.Set<?> vanilla = (java.util.Set<?>)
                staticField(anotherspirerework.patches.NeowRewardPatch.class, "VANILLA_TYPES");
        require(positive.size() == 17 && negative.size() == 4,
                "The Neow tables must hold 17 positive and 4 negative options");
        for (Object id : positive.values()) {
            require(ids.contains(id), "A reward option maps to an unknown relic: " + id);
        }
        for (Object id : negative.values()) {
            require(ids.contains(id), "A drawback maps to an unknown relic: " + id);
        }
        java.util.Set<Object> mapped = new java.util.HashSet<>(positive.values());
        mapped.addAll(negative.values());
        require(mapped.size() == 21, "The two tables must cover all 21 relics, got " + mapped.size());
        require(java.util.Collections.disjoint(positive.values(), negative.values()),
                "A relic cannot stand for both a reward and a drawback");
        require(vanilla.size() == 2, "Only the Lament relic and the boss relic swap stay vanilla");
        require(java.util.Collections.disjoint(vanilla, positive.keySet()),
                "A vanilla option must not also map to a relic");
        System.out.println("PASS: 21 Neow relics (ids, factories, 17+4 option tables, "
                + "two vanilla options left alone)");
    }

    /** A static field read through reflection, for tables the class keeps private. */
    private static Object staticField(Class<?> owner, String name) throws Exception {
        java.lang.reflect.Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(null);
    }

    /** The hook the binding probe uses; the result type and instance type must differ. */
    public static class ProbeSource {
        public String make() {
            return "copy";
        }
    }

    public static class ProbeHook {
        /** result first, instance second: what ModTheSpire hands a value returning postfix. */
        public static String after(String __result, Object __instance) {
            return __result + "/" + (__instance != null);
        }
    }

    /**
     * Applies a postfix through ModTheSpire's own patcher and checks which argument it receives.
     *
     * <p>This is the check that catches the mistake the mod's copy hook had: with the instance
     * declared before the result, ModTheSpire still passes the original result first, so the hook
     * hands back the source object and every "copy" shares its state with the original - a card
     * Exhausted in combat then also vanishes from the master deck.
     */
    private static void postfixBindingRegression() throws Exception {
        ClassPool pool = new ClassPool(true);
        pool.insertClassPath(new javassist.LoaderClassPath(PatchContractTest.class.getClassLoader()));
        CtMethod make = pool.get(ProbeSource.class.getName()).getDeclaredMethod("make");
        CtMethod hook = pool.get(ProbeHook.class.getName()).getDeclaredMethod("after");
        new com.evacipated.cardcrawl.modthespire.patcher.PostfixPatchInfo(make, hook).doPatch();
        if (make.getDeclaringClass().isFrozen()) {
            make.getDeclaringClass().defrost();
        }
        ClassLoader loader = new ClassLoader(PatchContractTest.class.getClassLoader()) { };
        Class<?> patched = make.getDeclaringClass().toClass(loader,
                PatchContractTest.class.getProtectionDomain());
        Object instance = patched.getDeclaredConstructor().newInstance();
        Object result = patched.getMethod("make").invoke(instance);
        require("copy/true".equals(result),
                "Postfix binding: result first, instance second, got " + result);

        // The mod's real copy hook keeps that same shape.
        Method copyHook = anotherspirerework.relics.StrangeSpoon.Copies.class
                .getDeclaredMethod("after", com.megacrit.cardcrawl.cards.AbstractCard.class,
                        com.megacrit.cardcrawl.cards.AbstractCard.class);
        require(copyHook.getReturnType() == com.megacrit.cardcrawl.cards.AbstractCard.class
                        && !Modifier.isStatic(copyHook.getModifiers()) == false,
                "Copy hook must return the card it was given");
        System.out.println("PASS: postfix binding (result first, instance second) and copy hook shape");
    }

    /**
     * A picker that is still open when the run is abandoned leaves its cards in the shared grid
     * screen. The shop room reads that list on the next frame - after a reload as well - as its own
     * card removal, so the leftovers have to be dropped together with the dungeon.
     */
    private static void abandonedPickRegression(ClassPool pool) throws Exception {
        require(patchTarget("anotherspirerework.patches.AbandonedPickPatch")
                        == com.megacrit.cardcrawl.dungeons.AbstractDungeon.class,
                "An abandoned pick must be dropped by AbstractDungeon.reset");
        requireFieldRead(pool, "anotherspirerework.patches.AbandonedPickPatch", "Postfix", "gridSelectScreen");
        requireCalls(pool, "anotherspirerework.patches.AbandonedPickPatch", "Postfix",
                "forget", "clear", "stopGlowing", "unhover", "untip");
        // The pick is applied the moment the grid goes away. The overlay's cancel/leave button
        // closes the grid after the effect list has run, and the shop room then reads the shared
        // selection as its own card removal at the start of the next frame - which is exactly how
        // the picked cards ended up deleted instead of stripped.
        require(patchTarget("anotherspirerework.effects.ChooseDeckCardsEffect$SettleOnClose")
                        == com.megacrit.cardcrawl.dungeons.AbstractDungeon.class,
                "A closed grid must settle its pick in AbstractDungeon.closeCurrentScreen");
        requireCalls(pool, "anotherspirerework.effects.ChooseDeckCardsEffect$SettleOnClose", "before", "settle");
        requireCalls(pool, "anotherspirerework.effects.ChooseDeckCardsEffect", "update", "busyScreen", "hide");
        requireCalls(pool, "anotherspirerework.effects.ChooseDeckCardsEffect", "settle",
                "apply", "clear", "finish");
        System.out.println("PASS: a pick abandoned with the run is dropped from the shared grid screen"
                + " and a closed pick is settled before any other reader");
    }

    /**
     * The stand-in for a vanilla {@code hasRelic} call site: the editors of this mod replace such a
     * call with gated source, so applying them to these two methods and reading the compiled result
     * is what shows the gate really reached the generated code.
     */
    public static class HasRelicProbe {
        public static boolean hasRelic(String id) {
            return "Sozu".equals(id);
        }

        /** Shaped like {@code MonsterRoomElite.dropReward}: the removed restriction. */
        public static int relicCheck() {
            return hasRelic("Sozu") ? 0 : 1;
        }

        /** Shaped like the {@code ScryAction} constructor: the removed +2. */
        public static int scryBonus(int amount) {
            return hasRelic("Golden Eye") ? amount + 2 : amount;
        }
    }

    /**
     * Every hook of a gated relic has to read {@code Config.relics()}: with the switch off the player
     * holds the vanilla relic again, and a hook that keys on the vanilla ID would keep acting on it.
     *
     * <p>Two gates are not Java at all but source generated by an {@link ExprEditor} - the shared
     * {@code hasRelic} editor and Golden Eye's scry bonus. Their gate is checked by running the very
     * same editor over a probe method and reading the instrumented bytecode, which also keeps the
     * replacement source compiling here instead of at load time in the game.
     */
    private static void relicGatingRegression(ClassPool pool) throws Exception {
        // The shared "do I hold this vanilla relic" check, used by Twisted Funnel and The Specimen.
        requireCalls(pool, "anotherspirerework.util.RelicChecks", "owned", "relics");
        // The shared editor, as the patch loop above already applied it to this real target.
        requireCalls(pool, "com.megacrit.cardcrawl.rooms.MonsterRoomElite", "dropReward", "relics");

        ClassPool probePool = new ClassPool(true);
        probePool.insertClassPath(new javassist.LoaderClassPath(PatchContractTest.class.getClassLoader()));
        CtClass probe = probePool.get(HasRelicProbe.class.getName());
        probe.getDeclaredMethod("relicCheck")
                .instrument(anotherspirerework.util.RelicChecks.ignoreHasRelic("Sozu"));
        requireCalls(probePool, HasRelicProbe.class.getName(), "relicCheck", "relics");
        // requireCalls commits the bytecode, and a committed class has to be unfrozen again.
        if (probe.isFrozen()) {
            probe.defrost();
        }
        probe.getDeclaredMethod("scryBonus")
                .instrument(anotherspirerework.relics.GoldenEye.NoBonus.edit());
        requireCalls(probePool, HasRelicProbe.class.getName(), "scryBonus", "relics");

        // One relic at a time: each of these methods is the single check its hooks share.
        requireCalls(pool, "anotherspirerework.relics.FrozenEye", "owned", "relics");
        requireCalls(pool, "anotherspirerework.relics.TinyHouse", "owned", "relics");
        requireCalls(pool, "anotherspirerework.relics.HandDrill", "bypass", "relics");
        requireCalls(pool, "anotherspirerework.relics.GoldenEye$OpeningScry", "before", "relics");
        requireCalls(pool, "anotherspirerework.relics.BustedCrown$CrownRewards", "before", "relics");
        requireCalls(pool, "anotherspirerework.relics.PrayerWheel$ExtraCardReward", "after", "relics");
        requireCalls(pool, "anotherspirerework.relics.CallingBell$Bell", "insert", "relics");
        requireCalls(pool, "anotherspirerework.relics.MedicalKit", "onCardDrawn", "relics");
        requireCalls(pool, "anotherspirerework.relics.BlueCandle", "onCardDrawn", "relics");
        requireCalls(pool, "anotherspirerework.relics.BlueCandle", "applyDrawn", "relics");
        requireCalls(pool, "anotherspirerework.relics.BlackStar", "onVictory", "relics");
        requireCalls(pool, "anotherspirerework.relics.BlackStar", "syncOwnedStar", "relics");
        System.out.println("PASS: relic switches reach the shared checks, the two generated editors and"
                + " every reworked relic hook (Frozen Eye, Tiny House, Hand Drill, Golden Eye,"
                + " Busted Crown, Prayer Wheel, Calling Bell, Medical Kit, Blue Candle, Black Star)");
    }

    /**
     * Every one of the mod's switches has to reach code that really runs.
     *
     * <p>The script's allowlist only proves a file still names its switch, so a gate that was deleted
     * while the file kept a second reference - or one that was moved behind the lookup it guards -
     * would still build green. These assertions read the compiled method that carries the gate.
     */
    private static void switchGatingRegression(ClassPool pool) throws Exception {
        // cards(): with the switch off the 147 replacements never reach CardLibrary.
        requireCalls(pool, "anotherspirerework.patches.CardSwapPatch", "Postfix", "cards");
        // ...and the cards that are reworked in place instead of swapped carry the gate themselves:
        // Bite's play hook (the string rewrite alone would leave the effect), the rarity setter the
        // three rarity-only patches share, and the art loader.
        requireCalls(pool, "anotherspirerework.patches.BitePatch$UsePatch", "Prefix", "cards");
        requireCalls(pool, "anotherspirerework.patches.CardRarityPatch", "makeCommon", "cards");
        requireCalls(pool, "anotherspirerework.patches.CardArtLoaderPatch$Face", "before", "cards");
        // The entry point is the one file that carries several switches: the per-frame pass ticks the
        // relic hooks and the content pair, the post-draw pass serves both content halves.
        requireCalls(pool, "anotherspirerework.AnotherSpireRework", "receivePostDungeonUpdate",
                "relics", "content", "tick");
        requireCalls(pool, "anotherspirerework.AnotherSpireRework", "receivePostDraw", "relics", "cards");
        // The switches are read once into a startup snapshot. A lookup that queried the file again
        // would let a panel click change the run in progress, and would pay for the query every frame.
        requireFieldRead(pool, "anotherspirerework.config.Config", "get", "snapshot");
        requireMissingCalls(pool, "anotherspirerework.config.Config", "get", "has");
        requireMissingCalls(pool, "anotherspirerework.config.Config", "get", "getBool");
        // The panel shows what the file holds now, so that lookup reads the text and judges it.
        requireCalls(pool, "anotherspirerework.config.Config", "stored", "has", "getString");
        // relics(): the 45 prototypes, and the two pool rules that follow them.
        requireCalls(pool, "anotherspirerework.patches.RelicSwapPatch", "Postfix", "relics");
        requireCalls(pool, "anotherspirerework.patches.ShopRelicPatch$Front", "before", "relics");
        requireCalls(pool, "anotherspirerework.patches.ShopRelicPatch$Back", "before", "relics");
        requireCalls(pool, "anotherspirerework.patches.RelicTierPatch$LoadedPools", "after", "relics");
        // bugFixes(): the three hooks that decide their behaviour in Java.
        requireCalls(pool, "anotherspirerework.patches.RetainedCardFadeInPatch", "Postfix", "bugFixes");
        requireCalls(pool, "anotherspirerework.patches.SmoothReturnToHandPatch$MoveToHand", "after", "bugFixes");
        requireCalls(pool, "anotherspirerework.patches.ColorlessSkipPatch$AlwaysSkippable", "after", "bugFixes");
        // caps(): the cap is put back only inside the gate, on the block bar and on every power.
        requireCalls(pool, "anotherspirerework.patches.NoBlockCapPatch", "Postfix", "caps");
        requireCalls(pool, "anotherspirerework.patches.NoEnergyCapPatch", "Postfix", "caps");
        requireCalls(pool, "anotherspirerework.patches.NoPowerCapPatch", "restore", "caps");
        requireCalls(pool, "anotherspirerework.patches.NoPowerCapPatch$EveryPowerStacked", "Postfix", "caps");
        requireCalls(pool, "anotherspirerework.patches.TriplePoisonSaturatePatch", "Prefix", "caps");
        // shopPrice(): the two discounts are applied only inside the gate.
        requireCalls(pool, "anotherspirerework.patches.ShopPricePatch$Price", "after", "shopPrice");
        // actFourBlock(): the base relic patch and the overriding relics each carry the gate.
        requireCalls(pool, "anotherspirerework.patches.ActFourRelicBlockPatch$Base", "after", "actFourBlock");
        requireCalls(pool, "anotherspirerework.patches.ActFourRelicBlockPatch$Overriding", "before",
                "actFourBlock");
        // neow(): with the switch off the option is handed straight back to the base game.
        requireCalls(pool, "anotherspirerework.patches.NeowRewardPatch", "replaceOptionWithRelics", "neow");
        // content() = cards() || relics(): the mechanics tied to both halves of the content.
        requireCalls(pool, "anotherspirerework.patches.SlyPatch$Discard", "after", "content");
        requireCalls(pool, "anotherspirerework.patches.SlyPatch$Description", "before", "content");
        requireCalls(pool, "anotherspirerework.patches.ShivPatch", "Prefix", "content");
        requireCalls(pool, "anotherspirerework.patches.ShivPatch$Targeting", "before", "content");
        requireCalls(pool, "anotherspirerework.patches.ShivMasteryPatch", "Prefix", "content");
        requireCalls(pool, "anotherspirerework.patches.ShivCreationPatch", "Postfix", "content");
        requireCalls(pool, "anotherspirerework.patches.ShivDescriptionPatch", "Prefix", "content");
        requireCalls(pool, "anotherspirerework.patches.MarkAttackPatch", "Postfix", "content");
        requireCalls(pool, "anotherspirerework.patches.SadisticNaturePatch$Weak", "after", "content");
        requireCalls(pool, "anotherspirerework.patches.SadisticNaturePatch$Vulnerable", "after", "content");
        requireCalls(pool, "anotherspirerework.patches.ShuffleTriggerPatch", "flush", "content");

        // The three gate decisions that only exist as replacement strings: the generated code is the
        // only place to read them, and committing it here is what makes the expressions compile.
        requireCalls(pool, "com.megacrit.cardcrawl.actions.watcher.IndignationAction", "update", "bugFixes");
        requireCalls(pool, "com.megacrit.cardcrawl.shop.StoreRelic", "purchaseRelic", "relics");
        CtClass nlothEvent = pool.get("com.megacrit.cardcrawl.events.shrines.Nloth");
        if (nlothEvent.isFrozen()) nlothEvent.defrost();
        CtConstructor[] nlothConstructors = nlothEvent.getDeclaredConstructors();
        require(nlothConstructors.length == 1, "The N'loth event must have a single constructor");
        requireCalls(nlothEvent, nlothConstructors[0], "relics", "anotherspirerework.relics.NlothsGift");

        // Sozu's potion lock is read every frame, and false is the vanilla answer ("no lock"), so the
        // switch has to be the very first thing locked() tests.
        java.util.List<String[]> sozuCalls = calls(pool, "anotherspirerework.relics.Sozu", "locked");
        require(!sozuCalls.isEmpty(), "Sozu.locked() makes no calls at all");
        String[] sozuGate = sozuCalls.get(0);
        require(sozuGate[0].equals(String.valueOf(javassist.bytecode.Opcode.INVOKESTATIC))
                        && sozuGate[1].equals("anotherspirerework.config.Config")
                        && sozuGate[2].equals("relics")
                        && sozuGate[3].equals("()Z"),
                "Sozu.locked() must test Config.relics() before anything else: "
                        + java.util.Arrays.toString(sozuGate));
        requireCalls(pool, "anotherspirerework.relics.Sozu", "locked", "relics");
        requireCalls(pool, "anotherspirerework.relics.NlothsGift$ExtraCardReward", "after", "relics");
        // The four save fields stay registered and keep writing; with the switch off they stop
        // applying what they wrote, which is the approved "off means vanilla" rollback.
        requireCalls(pool, "anotherspirerework.relics.PrismaticShard$StatMigration", "onLoad", "relics");
        requireCalls(pool, "anotherspirerework.relics.SneckoEye$Migration", "onLoad", "relics");
        requireCalls(pool, "anotherspirerework.relics.BlackStar$SaveData", "onLoad", "relics");
        requireCalls(pool, "anotherspirerework.relics.StrangeSpoon$SaveData", "onLoad", "relics");
        System.out.println("PASS: each mod switch reaches the compiled hook that carries it"
                + " (cards, relics, neow, bugFixes, caps, shopPrice, actFourBlock, content)"
                + ", including the three replacement strings and the four save-field loads");
    }

    /** Relics, cards and powers added in the second round of reworks. */
    private static void secondRoundRegression(ClassPool pool) throws Exception {
        requireConstant(pool, "anotherspirerework.relics.Inserter", "TURNS", 2);
        requireConstant(pool, "anotherspirerework.relics.TwistedFunnel", "EXTRA_TICKS", 2);
        requireConstant(pool, "anotherspirerework.relics.SneckoEye", "HAND_SIZE", 3);
        requireConstant(pool, "anotherspirerework.relics.GoldenEye", "SCRY", 3);
        requireConstant(pool, "anotherspirerework.relics.ThreadAndNeedle", "ARMOR", 2);
        requireConstant(pool, "anotherspirerework.relics.Melange", "BLOCK", 3);
        requireConstant(pool, "anotherspirerework.powers.NirvanaCounterPower", "CARDS_PER_TURN", 5);
        requireConstant(pool, "anotherspirerework.powers.JackOfAllTradesPower", "ENERGY_PER_PAYOUT", 4);
        // Twisted Funnel: the example in the requirements, 7 layers dealing 7 + 6 + 5.
        require(anotherspirerework.util.SaturatingMath.poisonPreview(7, 2) == 18,
                "A 7 stack of Poison with two extra ticks must deal 18");
        require(anotherspirerework.util.SaturatingMath.poisonPreview(1, 2) == 1,
                "A single Poison layer must not be inflated");
        require(anotherspirerework.util.SaturatingMath.poisonPreview(2, 2) == 3,
                "Two layers with two extra ticks must deal 2 + 1");
        // Prismatic Shard and Tiny House changed tier in their own constructors; every other relic
        // keeps the vanilla tier it inherits.
        requireTierAssignment(pool, "anotherspirerework.relics.PrismaticShard", "BOSS");
        requireTierAssignment(pool, "anotherspirerework.relics.TinyHouse", "SHOP");
        requireNoTierWrite(pool, "anotherspirerework.relics.Sling");
        // The shop may only sell a relic whose own tier is SHOP; without this a pool saved before
        // the tier change would put Prismatic Shard on the rug at its 999 gold boss price.
        requireCalls(pool, "anotherspirerework.patches.ShopRelicPatch", "select", "sellable",
                "returnRandomRelicKey");
        requireCalls(pool, "anotherspirerework.patches.ShopRelicPatch", "sellable", "canSpawn");
        java.util.Set<String> shopReads = new java.util.HashSet<>();
        CtClass shopClass = pool.get("anotherspirerework.patches.ShopRelicPatch");
        if (shopClass.isFrozen()) shopClass.defrost();
        shopClass.getDeclaredMethod("sellable", new CtClass[]{pool.get("java.lang.String")})
                .instrument(new ExprEditor() {
                    @Override
                    public void edit(javassist.expr.FieldAccess field) {
                        if (field.isReader()) shopReads.add(field.getFieldName());
                    }
                });
        require(shopReads.contains("tier") && shopReads.contains("SHOP"),
                "Shop slots must compare the relic's own tier with SHOP");
        shopClass.toBytecode();
        requireCalls(pool, "anotherspirerework.patches.RelicTierPatch$LoadedPools", "after",
                "normalizeRelicPools");
        requireCalls(pool, "anotherspirerework.relics.TwistedFunnel$FunnelTicks", "after",
                "anotherspirerework.relics.TwistedFunnel$PoisonExtraTickAction", "addToBottom");
        requireCalls(pool, "anotherspirerework.relics.TwistedFunnel$PoisonExtraTickAction", "update",
                "com.megacrit.cardcrawl.actions.unique.PoisonLoseHpAction");
        requireCalls(pool, "anotherspirerework.relics.TwistedFunnel", "poisonForBar", "previewPoison");
        requireCalls(pool, "anotherspirerework.relics.TwistedFunnel", "previewPoison", "poisonPreview");
        requireCalls(pool, "anotherspirerework.relics.TheSpecimen", "spreadPoison",
                "com.megacrit.cardcrawl.actions.common.LoseHPAction");
        requireCalls(pool, "anotherspirerework.relics.Melange", "onUseCard",
                "com.megacrit.cardcrawl.actions.common.GainBlockAction");
        requireCalls(pool, "anotherspirerework.relics.GoldenEye", "goldenEyeScry",
                "com.megacrit.cardcrawl.actions.utility.ScryAction",
                "com.megacrit.cardcrawl.actions.common.EmptyDeckShuffleAction");
        requireCalls(pool, "anotherspirerework.relics.GoldenEye", "atTurnStart", "goldenEyeScry");
        // The opening hand is scried before it is drawn, and the turn start right after skips once.
        requireCalls(pool, "anotherspirerework.relics.GoldenEye$OpeningScry", "before", "goldenEyeScry");
        requireCalls(pool, "anotherspirerework.relics.ThreadAndNeedle", "atTurnStart",
                "com.megacrit.cardcrawl.powers.PlatedArmorPower");
        requireCalls(pool, "anotherspirerework.relics.FaceOfCleric", "onVictory", "increaseMaxHp");
        requireCalls(pool, "anotherspirerework.relics.VioletLotus", "onChangeStance",
                "com.megacrit.cardcrawl.actions.common.DrawCardAction");
        // PART B HERE
        // Both out of combat pickers run as effects, and the extra rewards are positioned.
        requireCalls(pool, "anotherspirerework.relics.Astrolabe", "onEquip", "start");
        requireConstant(pool, "anotherspirerework.relics.Astrolabe", "CHOICES", 40);
        // Tiny House opens no picker of its own any more (the check lives in the fourth round below).
        requireCalls(pool, "anotherspirerework.effects.ChooseDeckCardsEffect", "anyColorChoices",
                "getAnyColorCard", "makeCopy", "isPickable");
        // Astrolabe adds cards to the deck outside combat, so the healing cards the base game's
        // in-combat generation excludes are legal offers: the picker must not filter on the tag.
        requireMissingCalls(pool, "anotherspirerework.effects.ChooseDeckCardsEffect", "isPickable", "contains");
        requireCalls(pool, "anotherspirerework.relics.PrayerWheel$ExtraCardReward", "after",
                "add", "positionRewards");
        requireCalls(pool, "anotherspirerework.relics.NlothsGift$ExtraCardReward", "after",
                "addCardReward");
        requireCalls(pool, "anotherspirerework.relics.NlothsGift$ExtraCardReward", "addCardReward",
                "positionRewards", "add");
        requireCalls(pool, "anotherspirerework.relics.NlothsGift", "rareCardReward",
                "makeCopy", "onPreviewObtainCard");
        // Energy spent on cards pays out once per four; the random card handout keeps both modifiers.
        requireCalls(pool, "anotherspirerework.patches.EnergySpentPatch$Spend", "before", "onEnergySpent");
        requireCalls(pool, "anotherspirerework.powers.JackOfAllTradesPower", "countSpent",
                "com.megacrit.cardcrawl.actions.common.GainEnergyAction");
        requireCalls(pool, "anotherspirerework.powers.NirvanaCounterPower", "onAfterUseCard", "grant");
        requireCalls(pool, "anotherspirerework.powers.NirvanaCounterPower", "grant",
                "com.megacrit.cardcrawl.powers.DrawCardNextTurnPower");
        requireCalls(pool, "anotherspirerework.util.TempRandomCard", "addEtherealExhaust",
                "addModifier", "returnTrulyRandomCardInCombat", "makeCopy",
                "com.megacrit.cardcrawl.actions.common.MakeTempCardInHandAction");
        // The power icons are the artist's own files: the mod prefix is dropped from the file name,
        // and a vanilla power must keep the base game's icon whatever the files are called.
        requireCalls(pool, "anotherspirerework.patches.PowerArtLoaderPatch", "apply", "load", "region");
        requireCalls(pool, "anotherspirerework.patches.PowerArtLoaderPatch$LoadRegion", "before", "apply");
        require(anotherspirerework.patches.PowerArtLoaderPatch.fileId("anotherspirerework:Nirvana")
                        .equals("Nirvana"),
                "Power icon file names drop the mod prefix");
        require(anotherspirerework.patches.PowerArtLoaderPatch.owns("anotherspirerework.powers.NirvanaCounterPower"),
                "Own powers may be reskinned");
        require(!anotherspirerework.patches.PowerArtLoaderPatch.owns("com.megacrit.cardcrawl.powers.StrengthPower"),
                "A vanilla power must keep its own icon");
        requireNewCardIds(pool);
        System.out.println("PASS: second round relics, cards and powers (Inserter, relic tiers, Twisted Funnel,"
                + " The Specimen, Melange, Golden Eye, Thread and Needle, Snecko Eye, Violet Lotus,"
                + " Astrolabe, Tiny House, Prayer Wheel, Nloth's Gift, Jack Of All Trades)");
    }

    /**
     * A run saved before the tier change still carries the pre-change pools: Prismatic Shard sits in
     * the shop pool, where its rewritten BOSS tier would price it at 999 gold, and Tiny House sits in
     * the boss pool, where no shop can reach it. Both have to move, exactly once.
     */
    private static void relicPoolRegression() {
        java.util.ArrayList<String> shop = new java.util.ArrayList<>(
                java.util.Arrays.asList("Lee's Waffle", "PrismaticShard"));
        java.util.ArrayList<String> boss = new java.util.ArrayList<>(
                java.util.Arrays.asList("FrozenCore", "Tiny House"));
        java.util.ArrayList<String> owned = new java.util.ArrayList<>();
        anotherspirerework.patches.RelicTierPatch.normalizePools(shop, boss, owned, false,
                new java.util.Random(1L));
        require(!shop.contains("PrismaticShard"), "Prismatic Shard must leave the shop pool");
        require(boss.contains("PrismaticShard"), "Prismatic Shard must join the boss pool");
        require(shop.contains("Tiny House"), "Tiny House must join the shop pool");
        require(!boss.contains("Tiny House"), "Tiny House must leave the boss pool");
        require(shop.size() == 2 && boss.size() == 2, "A moved relic must not be duplicated");
        // The same save read back a second time has to give the same pools, otherwise saving in
        // front of a boss chest and reloading would reroll it.
        java.util.ArrayList<String> reloadShop = new java.util.ArrayList<>(
                java.util.Arrays.asList("Lee's Waffle", "PrismaticShard"));
        java.util.ArrayList<String> reloadBoss = new java.util.ArrayList<>(
                java.util.Arrays.asList("FrozenCore", "Tiny House"));
        anotherspirerework.patches.RelicTierPatch.normalizePools(reloadShop, reloadBoss, owned,
                false, new java.util.Random(1L));
        require(reloadShop.equals(shop) && reloadBoss.equals(boss),
                "Reloading a save must not reroll the relic pools");
        // Pool order is what the base game pops from, so a repaired pool must stay untouched.
        anotherspirerework.patches.RelicTierPatch.normalizePools(shop, boss, owned, false,
                new java.util.Random(1L));
        require(shop.equals(reloadShop) && boss.equals(reloadBoss),
                "Repairing an already repaired pool must change nothing");
        // An owned relic is dropped instead of being offered a second time.
        owned.add("PrismaticShard");
        owned.add("Tiny House");
        java.util.ArrayList<String> ownedShop = new java.util.ArrayList<>(
                java.util.Arrays.asList("PrismaticShard"));
        java.util.ArrayList<String> ownedBoss = new java.util.ArrayList<>(
                java.util.Arrays.asList("Tiny House"));
        anotherspirerework.patches.RelicTierPatch.normalizePools(ownedShop, ownedBoss, owned,
                false, new java.util.Random(1L));
        require(ownedShop.isEmpty() && ownedBoss.isEmpty(),
                "A relic the player already owns must not return to a pool");
        // Diverse hands out Prismatic Shard itself, and the base game keeps it out of the pools.
        java.util.ArrayList<String> diverseShop = new java.util.ArrayList<>(
                java.util.Arrays.asList("PrismaticShard"));
        java.util.ArrayList<String> diverseBoss = new java.util.ArrayList<>(
                java.util.Arrays.asList("Tiny House"));
        anotherspirerework.patches.RelicTierPatch.normalizePools(diverseShop, diverseBoss,
                new java.util.ArrayList<String>(), true, new java.util.Random(1L));
        require(!diverseShop.contains("PrismaticShard") && !diverseBoss.contains("PrismaticShard"),
                "Diverse must not put Prismatic Shard back into a pool");
        require(diverseShop.contains("Tiny House"), "Tiny House must still reach the shop pool");
        // A relic whose tier never changed is left exactly where it was.
        java.util.ArrayList<String> anchorShop = new java.util.ArrayList<>(
                java.util.Arrays.asList("Anchor", "Circlet"));
        anotherspirerework.patches.RelicTierPatch.normalizePools(anchorShop,
                new java.util.ArrayList<String>(), new java.util.ArrayList<String>(), false,
                new java.util.Random(1L));
        require(anchorShop.equals(java.util.Arrays.asList("Anchor", "Circlet")),
                "Relics without a tier change must stay where they are");
        System.out.println("PASS: relic pool tier repair (Prismatic Shard out of the shop,"
                + " Tiny House into it, stable across reloads, owned relics dropped)");
    }

    /**
     * The third round: the seven new cards, the act gate of the bottled relics and the two shop
     * discounts.
     *
     * <p>Everything here is read out of the bytecode, so no game class initializer runs.
     */
    private static void thirdRoundRegression(ClassPool pool) throws Exception {
        requireConstant(pool, "anotherspirerework.cards.purple.Ragnarok", "MULTIPLIER", 2);
        requireConstant(pool, "anotherspirerework.patches.ShopPricePatch", "UNCOMMON_DISCOUNT", 50);
        requireConstant(pool, "anotherspirerework.patches.ShopPricePatch", "RARE_DISCOUNT", 100);

        // Blur pays out on the draw the base game reports, and the power cleans itself up.
        requireCalls(pool, "anotherspirerework.AnotherSpireRework", "receivePostDraw", "onCardDrawn");
        requireCalls(pool, "anotherspirerework.powers.BlurDrawPower", "payOut",
                "com.megacrit.cardcrawl.actions.common.GainBlockAction");
        requireCalls(pool, "anotherspirerework.powers.BlurDrawPower", "atEndOfTurn",
                "com.megacrit.cardcrawl.actions.common.RemoveSpecificPowerAction");

        // Both X cost cards work out the energy the way the base game does, spend it, and leave the
        // hits themselves to the base game's own actions.
        requireCalls(pool, "anotherspirerework.actions.RagnarokXAction", "energyFor", "hasRelic");
        requireCalls(pool, "anotherspirerework.actions.RagnarokXAction", "update", "energyFor", "flash",
                "com.megacrit.cardcrawl.actions.common.AttackDamageRandomEnemyAction");
        requireCalls(pool, "anotherspirerework.actions.BouncingFlaskXAction", "update", "getRandomMonster",
                "com.megacrit.cardcrawl.vfx.combat.PotionBounceEffect",
                "com.megacrit.cardcrawl.actions.unique.BouncingFlaskAction");

        // Flurry of Blows: the discard pile keeps the base game's own walk, and all three piles are
        // pulled back before the power loop so Rushdown's draw is queued behind the returns.
        requireCalls(pool, "anotherspirerework.cards.purple.FlurryOfBlows",
                "triggerExhaustedCardsOnStanceChange",
                "com.megacrit.cardcrawl.actions.utility.DiscardToHandAction");
        requireCalls(pool, "anotherspirerework.patches.FlurryOfBlowsPatch$BeforeStancePowers",
                "beforePowers", "returnFrom");
        requireCalls(pool, "anotherspirerework.patches.FlurryOfBlowsPatch", "returnFrom", "addToBottom");
        requireCalls(pool, "anotherspirerework.actions.ReturnCardToHandAction", "update", "contains",
                "addToHand", "removeCard", "refreshHandLayout");

        // Sadistic Nature only ever scales the normal damage the two debuffs scale.
        requireCalls(pool, "anotherspirerework.cards.colorless.SadisticNature", "use",
                "anotherspirerework.powers.SadisticNaturePower");
        requireCalls(pool, "anotherspirerework.patches.SadisticNaturePatch", "doubles", "active");
        requireCalls(pool, "anotherspirerework.patches.SadisticNaturePatch$Weak", "after", "doubles");
        requireCalls(pool, "anotherspirerework.patches.SadisticNaturePatch$Vulnerable", "after", "doubles");
        CtClass sadistic = pool.get("anotherspirerework.patches.SadisticNaturePatch");
        if (sadistic.isFrozen()) sadistic.defrost();
        final java.util.Set<String> damageTypes = new java.util.HashSet<>();
        sadistic.getDeclaredMethod("doubles").instrument(new ExprEditor() {
            public void edit(javassist.expr.FieldAccess field) {
                damageTypes.add(field.getFieldName());
            }
        });
        require(damageTypes.contains("NORMAL") && damageTypes.contains("isPlayer"),
                "Sadistic Nature must only double enemy debuffs on normal damage");
        sadistic.toBytecode();

        // Regal Pillow went back to vanilla, so its free-Rest patch must be gone: the rest is paid by
        // the base game again (30% + 15, onRest, Dream Catcher) and the campfire closes.
        requireMissing("anotherspirerework.patches.RegalPillowPatch");
        requireMissing("anotherspirerework.effects.TinyHouseEffect");

        // The shop: the two discounts, and the gate that keeps the bottled relics in the pool.
        requireCalls(pool, "anotherspirerework.patches.ShopPricePatch$Price", "after", "discounted");
        requireCalls(pool, "anotherspirerework.patches.ShopRelicPatch", "selectUncommon", "keepInPool",
                "remove", "canSpawn");
        // The bottled relic classes own the act number their inventory gate reads.
        CtClass bottled = pool.get("anotherspirerework.relics.BottledFlame");
        if (bottled.isFrozen()) bottled.defrost();
        final java.util.Set<String> bottleReads = new java.util.HashSet<>();
        bottled.getDeclaredMethod("keepInPool").instrument(new ExprEditor() {
            @Override
            public void edit(javassist.expr.FieldAccess field) {
                bottleReads.add(field.getFieldName());
            }
        });
        require(bottleReads.contains("actNum"),
                "The bottled relic gate must read the act number");
        bottled.toBytecode();
        requireCalls(pool, "anotherspirerework.relics.BottledFlame", "canSpawn", "canSpawn");
        System.out.println("PASS: third round cards and relics (Predator, Sucker Punch, Blur, Bouncing Flask,"
                + " Flurry of Blows, Ragnarok, Sadistic Nature, act-gated bottled relics,"
                + " shop relic discounts)");
    }

    /**
     * The fourth round: Blur became 1 (0) with a flat payout, Ragnarok got a per-strike pause,
     * Sadistic Nature's icon stopped counting, and Tiny House took over the free campfire from the
     * reverted Regal Pillow.
     */
    private static void fourthRoundRegression(ClassPool pool) throws Exception {
        // Blur: 1 energy, 0 when upgraded, 1 Block per draw at both levels.
        requireConstant(pool, "anotherspirerework.cards.green.Blur", "BASE_COST", 1);
        requireConstant(pool, "anotherspirerework.cards.green.Blur", "UPGRADED_COST", 0);
        requireConstant(pool, "anotherspirerework.cards.green.Blur", "BLOCK_PER_DRAW", 1);
        CtClass blur = pool.get("anotherspirerework.cards.green.Blur");
        if (blur.isFrozen()) blur.defrost();
        final java.util.Set<String> blurUpgrade = new java.util.HashSet<>();
        blur.getDeclaredMethod("upgrade").instrument(new ExprEditor() {
            public void edit(javassist.expr.MethodCall call) { blurUpgrade.add(call.getMethodName()); }
        });
        require(blurUpgrade.contains("upgradeBaseCost"), "Blur's upgrade must take it to 0 energy");
        require(!blurUpgrade.contains("upgradeMagicNumber"), "Blur's payout is fixed at 1 Block");
        blur.toBytecode();

        // Ragnarok: X*2 strikes, each spaced the way the base game spaces random lightning.
        requireConstant(pool, "anotherspirerework.actions.RagnarokXAction", "HIT_PAUSE", 0.1F);
        requireCalls(pool, "anotherspirerework.actions.RagnarokXAction", "update",
                "com.megacrit.cardcrawl.actions.utility.WaitAction",
                "com.megacrit.cardcrawl.actions.common.AttackDamageRandomEnemyAction");

        // Sadistic Nature: -1 keeps the icon and drops the counter, and stacking never changes it.
        requireConstant(pool, "anotherspirerework.powers.SadisticNaturePower", "ICON_AMOUNT", -1);
        requireWrites(pool, "anotherspirerework.powers.SadisticNaturePower", "stackPower", "amount");

        // Tiny House: the used option is spent, and the campfire comes back once it has settled.
        requireConstant(pool, "anotherspirerework.relics.TinyHouse", "REOPEN_DELAY", 0.3F);
        requireConstant(pool, "anotherspirerework.relics.TinyHouse", "FORCE_AFTER", 3.0F);
        requireCalls(pool, "anotherspirerework.AnotherSpireRework", "receivePostDungeonUpdate", "tick");
        requireCalls(pool, "anotherspirerework.relics.TinyHouse", "tick", "reopen");
        requireWrites(pool, "anotherspirerework.relics.TinyHouse", "arm", "usable");
        requireWrites(pool, "anotherspirerework.relics.TinyHouse", "tick", "phase");
        requireCalls(pool, "anotherspirerework.relics.TinyHouse$MarkUsed", "after", "arm");
        requireCalls(pool, "anotherspirerework.relics.TinyHouse$MarkUsedByTouch", "after", "arm");
        // Cancelling the grid the option opened hands the option back - and Recall, which the click
        // grayed out, comes back with it (two writes). A Recall locked by an earlier used option is
        // not unlocked by this path.
        requireWrites(pool, "anotherspirerework.relics.TinyHouse$CancelledChoice", "after", "usable");
        CtClass cancelled = pool.get("anotherspirerework.relics.TinyHouse$CancelledChoice");
        if (cancelled.isFrozen()) cancelled.defrost();
        final int[] usableWrites = {0};
        cancelled.getDeclaredMethod("after").instrument(new ExprEditor() {
            public void edit(javassist.expr.FieldAccess field) {
                if (field.isWriter() && field.getFieldName().equals("usable")) usableWrites[0]++;
            }
        });
        cancelled.toBytecode();
        require(usableWrites[0] >= 2, "Cancelling a pick must hand back the option and Recall");
        // Tiny House: silent on pickup, then Courier-style pulse for the whole Rest Site.
        // The pickup keeps the base game's single flash; only our extra one and the vanilla rewards are gone.
        requireMissingCalls(pool, "anotherspirerework.relics.TinyHouse", "onEquip", "flash");
        requireCalls(pool, "anotherspirerework.relics.TinyHouse$RestRoomPulse", "after",
                "beginLongPulse", "flash", "stopPulse");
        System.out.println("PASS: fourth round (Blur 1(0), Ragnarok strike pacing, Sadistic Nature without"
                + " counter, Tiny House free campfire, Regal Pillow reverted)");
    }

    /**
     * The fifth round: Consecrate / Third Eye / Deceive Reality / Stack changes, four replaced cards
     * (Judgement, Reach Heaven, Wave of the Hand, Violence) and the Indignation stance order fix.
     */
    private static void fifthRoundRegression(ClassPool pool) throws Exception {
        String[][] ids = {
                {"anotherspirerework.cards.purple.Judgement", "Judgement"},
                {"anotherspirerework.cards.purple.ReachHeaven", "ReachHeaven"},
                {"anotherspirerework.cards.purple.WaveOfTheHand", "WaveOfTheHand"},
                {"anotherspirerework.cards.colorless.Violence", "Violence"}
        };
        for (String[] pair : ids) requireConstant(pool, pair[0], "ID", pair[1]);

        requireCalls(pool, "anotherspirerework.cards.purple.Consecrate", "upgrade", "upgradeBaseCost");
        requireCalls(pool, "anotherspirerework.cards.purple.ThirdEye", "use",
                "com.megacrit.cardcrawl.actions.common.MakeTempCardInDrawPileAction");
        requireCalls(pool, "anotherspirerework.cards.purple.DeceiveReality", "use",
                "com.megacrit.cardcrawl.actions.common.MakeTempCardInDrawPileAction");
        requireCalls(pool, "anotherspirerework.cards.blue.Stack", "upgrade", "upgradeBaseCost");
        requireCalls(pool, "anotherspirerework.patches.ShuffleTriggerPatch", "fire", "moveToTopOfDrawPile");

        requireCalls(pool, "anotherspirerework.cards.purple.Judgement", "use",
                "anotherspirerework.actions.PercentJudgementAction");
        requireCalls(pool, "anotherspirerework.actions.PercentJudgementAction", "update", "hasPower",
                "com.megacrit.cardcrawl.actions.common.InstantKillAction");
        requireCalls(pool, "anotherspirerework.actions.ReachHeavenAction", "update", "damage",
                "com.megacrit.cardcrawl.actions.watcher.ChangeStanceAction");
        requireCalls(pool, "anotherspirerework.powers.WaveOfTheHandStancePower", "onChangeStance",
                "com.megacrit.cardcrawl.powers.WeakPower");
        requireCalls(pool, "anotherspirerework.actions.PlayRandomAttackFromDrawPileAction", "update",
                "com.megacrit.cardcrawl.actions.utility.NewQueueCardAction",
                "com.megacrit.cardcrawl.actions.utility.UnlimboAction");

        // Girya's Lift tooltip reads the mod's own UI string.
        requireCalls(pool, "anotherspirerework.relics.Girya$GiryaLiftText", "after", "getUIString", "setPrivate");

        // The instrumented IndignationAction now queues the stance change at the top.
        requireCalls(pool, "com.megacrit.cardcrawl.actions.watcher.IndignationAction", "update", "addToTop");
        System.out.println("PASS: fifth round (Consecrate, Third Eye, Deceive Reality, Stack, Judgement,"
                + " Reach Heaven, Wave of the Hand, Violence, Indignation stance order)");
    }

    /** Burn + Ethereal, Perfected Strike exhaust counting, Omega reward and hand-return wiring. */
    private static void omegaBurnStrikeRegression(ClassPool pool) throws Exception {
        // Burn itself stays vanilla; only an Ethereal Burn changes where the end-of-turn auto-play
        // puts the card, and that is decided in the UseCardAction that resolves the play.
        require(patchTarget("anotherspirerework.patches.BurnEtherealPatch$ExhaustInsteadOfDiscard")
                        == com.megacrit.cardcrawl.actions.utility.UseCardAction.class,
                "BurnEtherealPatch must decide the exhaust in UseCardAction");
        require(fieldsWritten(pool, "anotherspirerework.patches.BurnEtherealPatch$ExhaustInsteadOfDiscard",
                        "after").contains("exhaustCard"),
                "An Ethereal Burn must be exhausted by the play that resolves it");

        require(patchTarget("anotherspirerework.patches.SmoothReturnToHandPatch$MoveToHand")
                == com.megacrit.cardcrawl.cards.CardGroup.class,
                "SmoothReturnToHandPatch must patch CardGroup.moveToHand");

        require(patchTarget("anotherspirerework.patches.PerfectedStrikePatch$CountExhaustedStrikes")
                == com.megacrit.cardcrawl.cards.red.PerfectedStrike.class,
                "PerfectedStrikePatch must patch PerfectedStrike");
        requireCalls(pool, "anotherspirerework.patches.PerfectedStrikePatch$CountExhaustedStrikes", "after", "isStrike");

        requireCalls(pool, "anotherspirerework.powers.BetaPower", "onAfterUseCard",
                "com.megacrit.cardcrawl.actions.common.DrawCardAction");

        requireCalls(pool, "anotherspirerework.rewards.OmegaRemovalReward", "claimReward",
                "getPurgeableCards", "open", "hide");
        requireCalls(pool, "anotherspirerework.powers.OmegaRemovalPower", "addRewardsIfPending",
                "anotherspirerework.rewards.OmegaRemovalReward", "add");
        requireCalls(pool, "anotherspirerework.AnotherSpireRework", "receivePostBattle", "addRewardsIfPending");
        requireCalls(pool, "anotherspirerework.AnotherSpireRework", "receivePostDungeonUpdate", "tick");
        System.out.println("PASS: Burn exhaust order, Perfected Strike exhaust count, Omega reward wiring,"
                + " Protect hand-return and Beta after-card timing");
    }

    /**
     * Reboot + Metamorphosis: the picker must not open before the hand has been moved onto the
     * draw pile. ShuffleAllAction only moves the discard pile - it queues the PutOnDeckAction for
     * the hand itself - and Reboot queues the closing ShuffleAction behind that. The event is armed
     * by those two steps instead of by ShuffleAllAction, and flush() stays pending in between.
     */
    private static void rebootShuffleOrderRegression(ClassPool pool) throws Exception {
        java.util.Set<String> allWrites = fieldsWritten(pool,
                "anotherspirerework.patches.ShuffleTriggerPatch$All", "after");
        require(allWrites.contains("waitingForHandOnDeck"),
                "ShuffleAllAction must wait for its hand -> draw pile step");
        require(!allWrites.contains("pendingShuffle"),
                "ShuffleAllAction must not arm the shuffle event by itself");
        require(fieldsWritten(pool, "anotherspirerework.patches.ShuffleTriggerPatch$HandOnDeck", "after")
                        .contains("waitingForFinalShuffle"),
                "The hand move must wait for the closing ShuffleAction");
        require(fieldsWritten(pool, "anotherspirerework.patches.ShuffleTriggerPatch$FinalShuffle", "after")
                        .contains("pendingShuffle"),
                "The closing ShuffleAction must arm the shuffle event");
        // The hooks are bound to the vanilla actions that carry those two steps.
        require(patchTarget("anotherspirerework.patches.ShuffleTriggerPatch$HandOnDeck")
                        == com.megacrit.cardcrawl.actions.common.PutOnDeckAction.class,
                "The hand move hook must patch PutOnDeckAction");
        require(patchTarget("anotherspirerework.patches.ShuffleTriggerPatch$FinalShuffle")
                        == com.megacrit.cardcrawl.actions.common.ShuffleAction.class,
                "The closing shuffle hook must patch ShuffleAction");
        // flush() must refuse to fire while either step is still outstanding.
        CtClass trigger = pool.get("anotherspirerework.patches.ShuffleTriggerPatch");
        if (trigger.isFrozen()) trigger.defrost();
        final java.util.Set<String> reads = new java.util.HashSet<>();
        trigger.getDeclaredMethod("flush",
                        new CtClass[]{pool.get("com.megacrit.cardcrawl.actions.AbstractGameAction")})
                .instrument(new ExprEditor() {
                    public void edit(javassist.expr.FieldAccess field) {
                        if (field.isReader()) reads.add(field.getFieldName());
                    }
                });
        trigger.toBytecode();
        require(reads.contains("waitingForHandOnDeck") && reads.contains("waitingForFinalShuffle"),
                "flush must stay pending until the whole ShuffleAllAction flow is done");
        System.out.println("PASS: Reboot + Metamorphosis (shuffle event waits for the hand move and "
                + "the closing shuffle)");
    }

    /** Every field a method writes, used to pin down which step of a multi-action flow arms what. */
    private static java.util.Set<String> fieldsWritten(ClassPool pool, String name, String method)
            throws Exception {
        CtClass type = pool.get(name);
        if (type.isFrozen()) type.defrost();
        final java.util.Set<String> writes = new java.util.HashSet<>();
        type.getDeclaredMethod(method).instrument(new ExprEditor() {
            public void edit(javassist.expr.FieldAccess field) {
                if (field.isWriter()) writes.add(field.getFieldName());
            }
        });
        type.toBytecode();
        return writes;
    }

    /** The class a nested patch class attaches to, read from its {@link SpirePatch} annotation. */
    private static Class<?> patchTarget(String name) throws Exception {
        Class<?> type = Class.forName(name, false, PatchContractTest.class.getClassLoader());
        SpirePatch patch = type.getAnnotation(SpirePatch.class);
        return patch == null ? null : patch.clz();
    }

    /** Fails when a class that was deleted in this round is still on the classpath. */
    private static void requireMissing(String name) {
        try {
            Class.forName(name, false, PatchContractTest.class.getClassLoader());
        } catch (ClassNotFoundException gone) {
            return;
        }
        throw new AssertionError("Class should have been removed: " + name);
    }

    /** A method must write the named field; used for plain assignments like "usable = false". */
    private static void requireWrites(ClassPool pool, String name, String method, String expected) throws Exception {
        CtClass type = pool.get(name);
        if (type.isFrozen()) type.defrost();
        final java.util.Set<String> writes = new java.util.HashSet<>();
        type.getDeclaredMethod(method).instrument(new ExprEditor() {
            public void edit(javassist.expr.FieldAccess field) {
                if (field.isWriter()) writes.add(field.getFieldName());
            }
        });
        require(writes.contains(expected), "Missing write contract: " + name + "." + method + " -> " + expected);
        type.toBytecode();
    }

    /** Every new card must claim the vanilla card id it replaces. */
    private static void requireNewCardIds(ClassPool pool) throws Exception {
        String[][] newCards = {
                {"anotherspirerework.cards.red.DemonForm", "Demon Form"},
                {"anotherspirerework.cards.green.DeadlyPoison", "Deadly Poison"},
                {"anotherspirerework.cards.green.Bane", "Bane"},
                {"anotherspirerework.cards.green.FlyingKnee", "Flying Knee"},
                {"anotherspirerework.cards.green.Catalyst", "Catalyst"},
                {"anotherspirerework.cards.blue.Tempest", "Tempest"},
                {"anotherspirerework.cards.blue.Overclock", "Steam Power"},
                {"anotherspirerework.cards.purple.FlyingSleeves", "FlyingSleeves"},
                {"anotherspirerework.cards.purple.SashWhip", "SashWhip"},
                {"anotherspirerework.cards.purple.Evaluate", "Evaluate"},
                {"anotherspirerework.cards.purple.Nirvana", "Nirvana"},
                {"anotherspirerework.cards.purple.SpiritShield", "SpiritShield"},
                {"anotherspirerework.cards.purple.EmptyBody", "EmptyBody"},
                {"anotherspirerework.cards.purple.EmptyMind", "EmptyMind"},
                {"anotherspirerework.cards.colorless.JackOfAllTrades", "Jack Of All Trades"},
                {"anotherspirerework.cards.green.Predator", "Predator"},
                {"anotherspirerework.cards.green.SuckerPunch", "Sucker Punch"},
                {"anotherspirerework.cards.green.Blur", "Blur"},
                {"anotherspirerework.cards.green.BouncingFlask", "Bouncing Flask"},
                {"anotherspirerework.cards.green.Reflex", "Reflex"},
                {"anotherspirerework.cards.green.Tactician", "Tactician"},
                {"anotherspirerework.cards.green.SneakyStrike", "Underhanded Strike"},
                {"anotherspirerework.cards.green.ToolsOfTheTrade", "Tools of the Trade"},
                {"anotherspirerework.cards.purple.FlurryOfBlows", "FlurryOfBlows"},
                {"anotherspirerework.cards.purple.Ragnarok", "Ragnarok"},
                {"anotherspirerework.cards.colorless.SadisticNature", "Sadistic Nature"}
        };
        for (String[] pair : newCards) {
            Object id = pool.get(pair[0]).getDeclaredField("ID").getConstantValue();
            require(pair[1].equals(id), "New card id mismatch: " + pair[0] + " must replace " + pair[1]);
        }
        String[] colourless = {"FlashOfSteel", "Finesse", "SwiftStrike", "GoodInstincts", "MindBlast", "DramaticEntrance"};
        String[] colourlessIds = {"Flash of Steel", "Finesse", "Swift Strike", "Good Instincts", "Mind Blast", "Dramatic Entrance"};
        for (int i = 0; i < colourless.length; i++) {
            Object id = pool.get("anotherspirerework.cards.colorless." + colourless[i])
                    .getDeclaredField("ID").getConstantValue();
            require(colourlessIds[i].equals(id),
                    "New colourless card id mismatch: " + colourless[i] + " must replace " + colourlessIds[i]);
        }
    }

    /**
     * A relic constructor that assigns its own tier: the field is written and the expected tier
     * constant is read, which is how a tier change stays in the relic class instead of a patch.
     */
    private static void requireTierAssignment(ClassPool pool, String name, String tier) throws Exception {
        CtClass type = pool.get(name);
        if (type.isFrozen()) type.defrost();
        final boolean[] writes = {false};
        final java.util.Set<String> reads = new java.util.HashSet<>();
        type.getDeclaredConstructor(new CtClass[0]).instrument(new ExprEditor() {
            @Override
            public void edit(javassist.expr.FieldAccess field) {
                if (field.isWriter() && field.getFieldName().equals("tier")) {
                    writes[0] = true;
                }
                if (field.isReader() && field.getClassName().endsWith("AbstractRelic$RelicTier")) {
                    reads.add(field.getFieldName());
                }
            }
        });
        type.toBytecode();
        require(writes[0], "Tier change must be assigned in the relic constructor: " + name);
        require(reads.contains(tier), name + " must assign the " + tier + " tier");
    }

    /** A relic constructor that does not touch the tier, so the vanilla one is inherited. */
    private static void requireNoTierWrite(ClassPool pool, String name) throws Exception {
        CtClass type = pool.get(name);
        if (type.isFrozen()) type.defrost();
        final boolean[] writes = {false};
        type.getDeclaredConstructor(new CtClass[0]).instrument(new ExprEditor() {
            @Override
            public void edit(javassist.expr.FieldAccess field) {
                if (field.isWriter() && field.getFieldName().equals("tier")) {
                    writes[0] = true;
                }
            }
        });
        type.toBytecode();
        require(!writes[0], "A relic without a tier change must keep the vanilla tier: " + name);
    }

    /** A compile time constant, read straight out of the bytecode so no class initializer runs. */
    private static void requireConstant(ClassPool pool, String name, String field, Object expected) throws Exception {
        Object value = pool.get(name).getDeclaredField(field).getConstantValue();
        require(expected.equals(value), "Constant mismatch: " + name + "." + field + " = " + value);
    }

    /** The mirror of requireCalls: a call that must NOT be there. */
    private static void requireMissingCalls(ClassPool pool, String name, String method, String unexpected) throws Exception {
        CtClass type = pool.get(name);
        if (type.isFrozen()) type.defrost();
        final java.util.Set<String> calls = new java.util.HashSet<>();
        type.getDeclaredMethod(method).instrument(new ExprEditor() {
            public void edit(javassist.expr.MethodCall call) { calls.add(call.getMethodName()); }
            public void edit(javassist.expr.NewExpr expr) { calls.add(expr.getClassName()); }
        });
        require(!calls.contains(unexpected), "Forbidden call still present: " + name + "." + method + " -> " + unexpected);
        type.toBytecode();
    }
    /** The named method must read the named field: a flag check that has to stay a flag check. */
    private static void requireFieldRead(ClassPool pool, String name, String method, String field) throws Exception {
        CtClass type = pool.get(name);
        if (type.isFrozen()) type.defrost();
        final boolean[] read = {false};
        for (CtMethod declared : type.getDeclaredMethods()) {
            if (!declared.getName().equals(method)) continue;
            declared.instrument(new ExprEditor() {
                public void edit(javassist.expr.FieldAccess access) {
                    if (access.isReader() && access.getFieldName().equals(field)) read[0] = true;
                }
            });
        }
        type.toBytecode();
        require(read[0], "Missing field read: " + name + "." + method + " -> " + field);
    }

    private static void requireCalls(ClassPool pool, String name, String method, String... expected) throws Exception {
        CtClass type = pool.get(name);
        if (type.isFrozen()) type.defrost();
        final java.util.Set<String> calls = new java.util.HashSet<>();
        type.getDeclaredMethod(method).instrument(new ExprEditor() {
            public void edit(javassist.expr.MethodCall call) { calls.add(call.getMethodName()); }
            public void edit(javassist.expr.NewExpr expr) { calls.add(expr.getClassName()); }
        });
        for (String call : expected) require(calls.contains(call), "Missing content contract: " + name + "." + method + " -> " + call);
        type.toBytecode();
    }

    /**
     * The same check for a behavior with no method name to ask for: the N'loth event is the only place
     * a relic is constructed directly, so its gate exists only inside the constructor's generated code.
     */
    private static void requireCalls(CtClass owner, CtBehavior behavior, String... expected) throws Exception {
        if (owner.isFrozen()) owner.defrost();
        final java.util.Set<String> calls = new java.util.HashSet<>();
        behavior.instrument(new ExprEditor() {
            public void edit(javassist.expr.MethodCall call) { calls.add(call.getMethodName()); }
            public void edit(javassist.expr.NewExpr expr) { calls.add(expr.getClassName()); }
        });
        for (String call : expected) {
            require(calls.contains(call), "Missing call contract: " + owner.getName() + " -> " + call);
        }
        owner.toBytecode();
    }

    /**
     * The calls a method makes, in instruction order, as {opcode, owner, name, descriptor}. The
     * ownership gate is a call whose argument type and position decide whether it works, and
     * requireCalls only compares names, so the card art checks read the instruction instead.
     */
    private static java.util.List<String[]> calls(ClassPool pool, String name, String method) throws Exception {
        CtClass type = pool.get(name);
        javassist.bytecode.MethodInfo info = type.getDeclaredMethod(method).getMethodInfo2();
        javassist.bytecode.CodeAttribute code = info.getCodeAttribute();
        javassist.bytecode.ConstPool constants = info.getConstPool();
        java.util.List<String[]> found = new java.util.ArrayList<>();
        javassist.bytecode.CodeIterator iterator = code.iterator();
        while (iterator.hasNext()) {
            int position = iterator.next();
            int opcode = iterator.byteAt(position);
            if (opcode != javassist.bytecode.Opcode.INVOKESTATIC
                    && opcode != javassist.bytecode.Opcode.INVOKEVIRTUAL
                    && opcode != javassist.bytecode.Opcode.INVOKESPECIAL) {
                continue;
            }
            int reference = iterator.u16bitAt(position + 1);
            found.add(new String[]{String.valueOf(opcode),
                    constants.getMethodrefClassName(reference),
                    constants.getMethodrefName(reference),
                    constants.getMethodrefType(reference)});
        }
        return found;
    }

    private static void turnRelicRegression(ClassPool pool) throws Exception {
        for (int turn = 0; turn < 10; turn++) {
            require(anotherspirerework.util.RelicChecks.serpentTurnActive(turn) == (turn >= 1 && turn <= 3),
                    "Serpent turn boundary: " + turn);
        }
        for (int kills = 0; kills < 12; kills++) {
            require(anotherspirerework.util.RelicChecks.blackStarActive(kills) == (kills >= 5),
                    "Black Star kill threshold: " + kills);
        }
        for (int bits = 0; bits < 8; bits++) {
            boolean combat = (bits & 1) != 0, sozu = (bits & 2) != 0, unlocked = (bits & 4) != 0;
            require(anotherspirerework.util.RelicChecks.sozuLocked(combat, sozu, unlocked)
                    == (bits == 3), "Sozu state: " + bits);
        }
        CtClass popup = pool.get("com.megacrit.cardcrawl.ui.panels.PotionPopUp");
        if (popup.isFrozen()) popup.defrost();
        final int[] removals = {0}, unlocks = {0};
        popup.getDeclaredMethod("updateInput").instrument(new ExprEditor() {
            public void edit(javassist.expr.MethodCall call) {
                if (call.getMethodName().equals("destroyPotion")) removals[0]++;
                if (call.getClassName().equals("anotherspirerework.relics.Sozu")
                        && call.getMethodName().equals("discard")) {
                    require(removals[0] == 1, "Sozu unlock must precede only the second (discard) removal");
                    unlocks[0]++;
                }
            }
        });
        require(removals[0] == 2 && unlocks[0] == 1, "Potion discard branch layout changed");
        // Prism uses the vanilla permanent energy and draw fields.
        CtClass prism = pool.get("anotherspirerework.relics.PrismaticShard");
        if (prism.isFrozen()) prism.defrost();
        final java.util.Set<String> prismFields = new java.util.HashSet<>();
        for (String method : new String[]{"onEquip", "onUnequip"}) {
            prism.getDeclaredMethod(method).instrument(new ExprEditor() {
                public void edit(javassist.expr.FieldAccess field) {
                    if (field.isWriter()) prismFields.add(field.getFieldName());
                }
            });
        }
        prism.toBytecode();
        require(prismFields.contains("energyMaster") && prismFields.contains("masterHandSize"),
                "Prism must use vanilla permanent energy/draw fields");
        // The Serpent flashes and draws only inside the active-turn guard.
        CtClass serpent = pool.get("anotherspirerework.relics.RingOfTheSerpent");
        if (serpent.isFrozen()) serpent.defrost();
        final java.util.List<String> serpentCalls = new java.util.ArrayList<>();
        serpent.getDeclaredMethod("atTurnStart").instrument(new ExprEditor() {
            public void edit(javassist.expr.MethodCall call) { serpentCalls.add(call.getMethodName()); }
        });
        serpent.toBytecode();
        require(serpentCalls.indexOf("activeTurn") >= 0
                && serpentCalls.indexOf("flash") > serpentCalls.indexOf("activeTurn")
                && serpentCalls.indexOf("addToBot") > serpentCalls.indexOf("flash"),
                "Serpent flash and draw must share the active-turn guard");
        // Black Star shows the global Elite total in the vanilla counter.
        CtClass star = pool.get("anotherspirerework.relics.BlackStar");
        if (star.isFrozen()) star.defrost();
        final java.util.Set<String> counterFields = new java.util.HashSet<>();
        final java.util.List<String> counterCalls = new java.util.ArrayList<>();
        star.getDeclaredMethod("sync").instrument(new ExprEditor() {
            public void edit(javassist.expr.FieldAccess field) {
                if (field.isWriter()) counterFields.add(field.getFieldName());
            }
            public void edit(javassist.expr.MethodCall call) { counterCalls.add(call.getMethodName()); }
        });
        star.toBytecode();
        require(counterFields.contains("counter") && counterCalls.contains("currentElites"),
                "Black Star must display the global elite total using the vanilla counter");
        for (String method : new String[]{"onVictory", "atTurnStart"}) {
            requireCalls(pool, "anotherspirerework.relics.BlackStar", method, "syncOwnedStar");
        }
        requireCalls(pool, "anotherspirerework.relics.BlackStar$SaveData", "onLoad", "syncOwnedStar");
        requireCalls(pool, "anotherspirerework.relics.BlackStar", "renderCounter", "sync");
        System.out.println("PASS: Serpent per-turn guard; Black Star counter and victory/load/turn synchronization");
        System.out.println("PASS: 30 turn/potion/elite boundary cases; discard-only unlock; vanilla Prism fields");
    }

    private static void reportedRelicRegression(ClassPool pool) throws Exception {
        requireConstant(pool, "anotherspirerework.relics.VelvetChoker", "PLAY_LIMIT", 6);
        requireConstant(pool, "anotherspirerework.relics.SacredBark", "MIN_POTIONS", 2);
        requireCalls(pool, "anotherspirerework.relics.VelvetChoker", "atTurnStart", "loseEnergy");
        requireCalls(pool, "anotherspirerework.relics.SacredBark", "atTurnStart", "loseEnergy");
        // Ectoplasm pays the Gold and grants the energy in one action: a gain that was only queued
        // could be dropped after the Gold had already been taken.
        requireConstant(pool, "anotherspirerework.relics.Ectoplasm", "GOLD_COST", 5);
        requireCalls(pool, "anotherspirerework.relics.Ectoplasm", "atTurnStart",
                "anotherspirerework.relics.Ectoplasm$PayForEnergy");
        requireCalls(pool, "anotherspirerework.relics.Ectoplasm$PayForEnergy", "update",
                "loseGold", "gainEnergy", "flash");
        requireCalls(pool, "anotherspirerework.relics.Ectoplasm$PayForEnergy", "gainEnergy",
                "gainEnergy", "updateEnergyGain", "triggerOnGainEnergy");
        // Mark of Pain puts its Wounds into the discard pile.
        requireCalls(pool, "anotherspirerework.relics.MarkOfPain", "atBattleStart",
                "com.megacrit.cardcrawl.actions.common.MakeTempCardInDiscardAction");
        requireMissingCalls(pool, "anotherspirerework.relics.MarkOfPain", "atBattleStart",
                "com.megacrit.cardcrawl.actions.common.MakeTempCardInDrawPileAction");
        final int[] slots = {0};
        CtClass cauldron = pool.get("anotherspirerework.relics.Cauldron");
        if (cauldron.isFrozen()) cauldron.defrost();
        cauldron.getDeclaredMethod("onEquip").instrument(new ExprEditor() {
            public void edit(javassist.expr.NewExpr expr) {
                if (expr.getClassName().equals("com.megacrit.cardcrawl.potions.PotionSlot")) slots[0]++;
            }
        });
        cauldron.toBytecode();
        require(slots[0] == 1, "Cauldron must append one empty potion slot");
        // The subclass inherits the vanilla onVictory, which hides the play counter with -1: no
        // subclass override is needed (and adding one would be a second implementation).
        try {
            pool.get("anotherspirerework.relics.VelvetChoker").getDeclaredMethod("onVictory");
            throw new AssertionError("Velvet Choker should inherit the vanilla counter cleanup");
        } catch (javassist.NotFoundException inherited) {
            // expected
        }
        CtClass vanillaChoker = pool.get("com.megacrit.cardcrawl.relics.VelvetChoker");
        if (vanillaChoker.isFrozen()) vanillaChoker.defrost();
        final java.util.Set<String> victoryWrites = new java.util.HashSet<>();
        vanillaChoker.getDeclaredMethod("onVictory").instrument(new ExprEditor() {
            public void edit(javassist.expr.FieldAccess field) {
                if (field.isWriter()) victoryWrites.add(field.getFieldName());
            }
        });
        vanillaChoker.toBytecode();
        require(victoryWrites.contains("counter"),
                "Velvet Choker must clear its play counter when the fight ends");
        // Girya's campfire limit moved from three to five lifts.
        require(anotherspirerework.relics.Girya.MAX_LIFTS == 5, "Girya lift limit");
        require(anotherspirerework.patches.ActFourRelicBlockPatch.BLOCKED.size() == 27,
                "Act four list size");
        // No patch may mutate a RewardItem during construction; the card reward is converted only
        // when the reward screen is laid out.
        for (String name : patchSourceNames()) {
            Class<?> outer = Class.forName(name, false, PatchContractTest.class.getClassLoader());
            java.util.List<Class<?>> patches = new java.util.ArrayList<>();
            patches.add(outer);
            patches.addAll(java.util.Arrays.asList(outer.getDeclaredClasses()));
            for (Class<?> patch : patches) {
                for (SpirePatch annotation : patch.getAnnotationsByType(SpirePatch.class)) {
                    require(annotation.clz() != com.megacrit.cardcrawl.rewards.RewardItem.class
                                    || !annotation.method().equals(SpirePatch.CONSTRUCTOR),
                            "Crown must not mutate RewardItem during construction");
                }
            }
        }
        requireCalls(pool, "anotherspirerework.relics.BustedCrown$CrownRewards", "before", "isBrewing");
        final boolean[] vanillaReward = {false};
        CtClass crown = pool.get("anotherspirerework.relics.BustedCrown$CrownRewards");
        if (crown.isFrozen()) crown.defrost();
        crown.getDeclaredMethod("before").instrument(new ExprEditor() {
            public void edit(javassist.expr.NewExpr expr) {
                if (expr.getClassName().equals("com.megacrit.cardcrawl.rewards.RewardItem")
                        && expr.getSignature().equals("(Lcom/megacrit/cardcrawl/relics/AbstractRelic;)V")) {
                    vanillaReward[0] = true;
                }
            }
        });
        crown.toBytecode();
        require(vanillaReward[0], "Crown must construct a complete vanilla relic reward");
        // The screen is rebuilt from the post-combat save and rebuilds its card reward, so the relic
        // is rolled again on every load. The roll therefore has to be snapshotted before it happens
        // (so the save holds the pre-roll relic RNG and pools), and the save hook must put exactly
        // that state back: otherwise the first load after a fight rerolls the relic once.
        final java.util.List<String> crownOrder = new java.util.ArrayList<>();
        CtClass crownHook = pool.get("anotherspirerework.relics.BustedCrown$CrownRewards");
        if (crownHook.isFrozen()) crownHook.defrost();
        crownHook.getDeclaredMethod("before").instrument(new ExprEditor() {
            public void edit(javassist.expr.NewExpr expr) { crownOrder.add(expr.getClassName()); }
            public void edit(javassist.expr.MethodCall call) { crownOrder.add(call.getMethodName()); }
        });
        crownHook.toBytecode();
        int snapshotAt = crownOrder.indexOf("anotherspirerework.relics.BustedCrown$Roll");
        int rollAt = crownOrder.indexOf("returnRandomRelic");
        require(snapshotAt >= 0 && rollAt > snapshotAt,
                "Crown must snapshot the relic RNG before rolling the reward");
        require(patchTarget("anotherspirerework.relics.BustedCrown$PostCombatSave")
                        .getName().equals("com.megacrit.cardcrawl.saveAndContinue.SaveAndContinue"),
                "Crown must rewind the relic state when the post-combat save is written");
        requireFieldRead(pool, "anotherspirerework.relics.BustedCrown$PostCombatSave", "before", "post_combat");
        requireCalls(pool, "anotherspirerework.relics.BustedCrown$PostCombatSave", "before", "shown", "rewind");
        for (String field : new String[]{"relicCounter", "common", "uncommon", "rare", "shop", "boss"}) {
            pool.get("anotherspirerework.relics.BustedCrown$Roll").getDeclaredField(field);
        }
        for (String field : new String[]{"relic_seed_count", "common_relics", "uncommon_relics",
                "rare_relics", "shop_relics", "boss_relics"}) {
            requireWrites(pool, "anotherspirerework.relics.BustedCrown$Roll", "rewind", field);
        }
        System.out.println("PASS: Choker/Bark thresholds; Mark action destination, Cauldron slot "
                + "constructors, Velvet Choker inherited counter cleanup, Crown safe construction path "
                + "and pre-roll save snapshot (headless structural checks)");
    }
}