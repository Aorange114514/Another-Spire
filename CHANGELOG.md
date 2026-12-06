> 本文件是 AnotherSpire Rework 的历史修复记录（按时间倒序），末尾附「实现与维护参考」。
> 改动清单见 [README.md](README.md)。


# AnotherSpire Rework

## 涅奥开局改为遗物、模组配置开关与既有实现门控

- 涅奥遗物：涅奥的开局选项不再当场结算，改为发放 `anotherspirerework:neow_*` 遗物（21 件：17 正面 + 4 负面），由遗物在拾起时结算一次；`patches/NeowRewardPatch` 整段接管 `NeowReward.activate`（先负面后正面、补写原版方法自带的 `metricData.addNeowData`），`relics/neow/NeowRelicCatalog` 的工厂表是 id、图标与文案键的唯一来源，遗物 `onEquip()` 为 `final` 且只转发 `apply()`（异常就地吞掉，否则 `NeowEvent.waitingToSave` 不置位、整局不存 `POST_NEOW`）。保留原版的 `THREE_ENEMY_KILL`（涅奥的哀叹）与 `BOSS_RELIC`（换 Boss 遗物）；每日挑战与试炼整项跳过。开屏统一走 `effects/ChooseDeckCardsEffect.openNow`，在遗物入栏的同一帧打开（`start()` 的 0.4 秒延迟留给商店/宝箱里的勺子、星系仪、星盘）。
- 配置开关：新增 `config/Config`（7 个 `boolean` 键，`SpireConfig("anotherspirerework", "config")`，首开逐键播种 `true`，读盘失败按全开）与 `config/ConfigPanel`（Mods 列表里的 Config 面板，顶部固定「改动需重启游戏生效」）；配置在启动期（`AnotherSpireRework` 构造器，早于两次替换）读成 `boolean` 快照，`get()`、7 个 getter 与 `content()` 只读快照，`set()` 只写文件并 `save()`、不动快照，所以面板改动下一次启动才生效；面板显示的开关状态取磁盘现值（`Config.stored`），不是快照。
- 门控改造：8 组开关（`cards`、`relics`、`neow`、`bugFixes`、`caps`、`shopPrice`、`actFourBlock`，以及派生项 `content() = cards() || relics()`）门控 52 个源码文件；有返回值的 Postfix 返回原值，`SpireReturn` 型 Prefix 返回 `SpireReturn.Continue()`。仪器补丁与被注入的字段/枚举在装载期就固定、运行期关不掉，所以开关要么写进被改写的表达式，要么让被调用的助手返回原版答案。替换表一个字未动，仍是 147 张卡与 45 件遗物。
- 门禁：`scripts/verify.ps1` 新增 8 组开关的文件白名单（52 个文件，缺 `Config.<key>()` 即失败；主类一处同时要求 `relics`/`cards`/`content` 三个键，单列为多键文件）与 21 件涅奥遗物的 id/工厂/双语 `RelicStrings`/药水奖励副标题断言；`PatchContractTest.switchGatingRegression()` 逐个开关校验编译后的门控调用（含三个只存在于替换串里的判定、就地改写的卡牌补丁、快照读取，以及面板用的磁盘现值读取），`PatchContractTest.neowRelicRegression()` 校验 21 个 id、工厂表与 17 + 4 的选项表。
- 终审修复（只修缺陷，开态行为不变）：`ConfigPanel.onCreate` 加重入守卫——BaseMod 的 `ModBadge` 每次点徽章都再调一次 `ModPanel.onCreate`，而它只用 `created` 守住自己的回调，子类加的控件会 8→16→24 叠加；`Config` 改为启动快照（见上），修掉「面板关掉开关后同一次会话里内容已替换、运行期门控却立刻失效」的半关状态；`verify.ps1` 的 `cards` 组从 1 个文件补到 12 个（Bite、Burn 虚无、卡图/能力图加载、稀有度、能量消耗、消耗记录、疾风连击、免费技能牌、充能球记录、完美打击、能力图），主类单列为多键文件；4 件「三选一」涅奥遗物在 `reward == null`（读档时 `makeCopy` 出来的原型副本）时只 `flash()`，不再静默 NPE；`getString` 改为只认 `true` / `false` 的白名单解析，其余按开并记 WARN（原先 `Boolean.parseBoolean` 会把 `cards=maybe` 读成关）。

验证：`powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify.ps1` 通过（双语 JSON 字段与词元、147 张唯一卡牌替换、45 件唯一遗物替换、21 件涅奥遗物、8 组开关的 52 个门控文件）。JDK 8 执行 `..\scripts\build.cmd` 通过（`mvn -B clean package`：325 个源文件、149 个补丁目标，`PatchContractTest` 与 30306 项算术检查全绿；`verify.ps1 -CheckJar` 通过，147 唯一替换，jar 4.00 MB）。负向验证：临时去掉 `BitePatch` 的 `cards()` 门控，`verify.ps1` 报 `patches\BitePatch.java must gate on Config.cards()`、`PatchContractTest` 报 `BitePatch$UsePatch.Prefix -> cards`；临时去掉主类 `relics()` 门控，分别报 `AnotherSpireRework.java must gate on Config.relics()` 与 `receivePostDungeonUpdate -> relics`；两处都按 SHA256 逐字节恢复。

仍需游戏内验收：涅奥的选项各选一次——正面遗物入栏即结算（金币、最大生命、三选一、删牌/升级/变化的开屏、三瓶药水的奖励界面），负面遗物先扣代价且不双扣，每日挑战与试炼仍是原版；面板 7 个开关逐个关掉后重启，卡牌/遗物替换、涅奥选项、上限钳制、商店定价、第四幕遗物池分别回到原版；两个总开关都关时奇巧、小刀、印记、残虐天性与洗牌触发一起失效。另外反复点开/关闭徽章面板，控件不叠加（仍是 1 行说明 + 7 个开关），面板显示的是配置文件里的现值；关掉任一开关但不重启时，同一次会话里该开关的效果不变（重启后才变）。

## 修复：Ragnarok 伤害残留与牌面恒显 0、毒预览溢出、Sozu 丢弃识别

- Ragnarok：`RagnarokXAction` 曾把 `baseDamage` 永久写回卡实例，污染弃牌堆展示、复制与再打出；现在先保存原值、设置单次打击伤害，并在排队的打击之后用 FIFO 恢复动作还原，力量/虚弱/易伤结算不变。预览由 `energyFor(this.energyOnUse)`（手牌中恒为 0）改为 `energyFor(-1)`，牌面按当前能量显示。
- `SaturatingMath.poisonPreview`：`int` 累加在接近 `Integer.MAX_VALUE` 时回绕为负，改为 `long` 累加、`fromLong` 饱和返回。
- Sozu：丢弃识别由「第 2 次 `TopPanel.destroyPotion` 调用」改为按语义区分——只有经过 `AbstractPotion.canDiscard()` 的 `destroyPotion`（丢弃分支）才解锁，喝/扔走 `canUse()` 分支不会解锁，不再依赖调用顺序。
- 模组兼容性：`CardArtLoaderPatch` 新增归属门禁 `owns`，只接管 `anotherspirerework.*` 的卡牌。BaseMod 的 `CustomCard` 构造器把占位名 `status/beta` 写进 `assetUrl`，原先每张外来模组的卡牌都会派生出候选名 `beta` 而命中本模组的 `beta.png`，卡面人像被画成贝塔；现在门禁收在 `texture()` 的第一步（`Face`、复用它的 `BetaFace` 以及 `Popup` 都经由这里取图），其他模组的卡牌保持原版或它们自己的绘制。

验证：JDK 25 `mvn -B test-compile` 通过（297 源文件）；游戏 JRE 8 运行 `SaturatingMathTest` 通过（30306 项检查，含新增溢出用例）；`PatchContractTest`（游戏 JRE 8）与 `verify.ps1` 通过。Ragnarok 弃牌堆/复制/再打出、Sozu 喝/扔不解锁仍需 JDK 8 构建 + 实机确认。ChooseDeckCardsEffect 已排查、未改。模组兼容性修复另经 JDK 8 执行 `..\scripts\build.cmd` 通过（`mvn -B clean package`：297 个源文件、148 个补丁目标，`PatchContractTest` 新增的归属判断与 `texture()` 首条调用、`BetaFace` 转发断言全绿；`verify.ps1 -CheckJar` 通过，147 唯一替换），并单独跑 `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify.ps1` 通过。

仍需游戏内验收：Ragnarok 打出后弃牌堆/复制/再打出伤害不残留、牌面随当前能量变化；Sozu 战斗中喝/扔不解锁、主动丢弃才解锁；毒预览大数值不显示负数；与新增卡牌的模组同时加载时，那些模组的卡牌显示各自卡图、本模组卡图不受影响（原版卡图与放大视图都要看）。

## 修复：勺子选牌被商店删牌服务吞掉（选中的牌被删除）

- 现象：在「奇怪的勺子」选牌界面点选卡牌后，若没有用界面自己的确认按钮结束选牌（按 ESC / 点商店的「离开」按钮、设置里退出、用重开本层的 mod 切层），这两张牌会被**直接从牌组删除**（扣金币、删牌价 +25、播 `PurgeCardEffect`），而不是去掉「消耗」；读档后商店重开时也会对残留的选牌再播一次删牌动画。星系仪/星盘选牌走同一路径也会被同样吞掉。
- 根因：`GridCardSelectScreen.selectedCards` 是**全游戏共享**的列表，商店房间每帧 `ShopRoom.update()` → `updatePurge()` 都读它。模组的选牌用原版「任意张数」模式：**点一张牌就写进 `selectedCards`**，要等界面关闭后由 `AbstractDungeon.effectList` 里的 effect 消费并清空。问题在于关界面的时机有两条路：
  1. 界面自己的确认按钮 → `GridCardSelectScreen.update()` 里调用 `closeCurrentScreen()`，仍在 `AbstractDungeon.update()` 的 screen 分支内；同一帧稍后就会更新 effectList，选牌来得及结算。
  2. 覆盖层的取消/离开按钮（商店「离开」、ESC）→ 在 `overlayMenu.update()` 里调用 `closeCurrentScreen()`，**已经在 effectList 更新之后**。下一帧 `AbstractDungeon.update()` 先按 `screen == NONE` 更新房间（`ShopRoom.update()` → `updatePurge()`），再更新 effectList —— 商店把这份选牌当成自己的删牌服务：`ShopScreen.purgeCard()` 扣金币、删牌价 +25，并对每张选中的牌 `masterDeck.removeCard()` + `PurgeCardEffect`。`masterDeck.removeCard()` 拿到的是牌组里的同一批对象，所以牌是真被删掉。
  3. 另一个入口：选牌界面可能开在已经打开的网格之上（0.4s 延迟内买了商店删牌服务），并继承它的 `previousScreen = SHOP`；确认后商店界面重开，`ShopScreen.updatePurge()`（同样读 `selectedCards`）也会吞掉选牌。
- 修复：
  - `effects.ChooseDeckCardsEffect$SettleOnClose`：给 `AbstractDungeon.closeCurrentScreen()` 加前缀补丁，在网格真正关闭**之前**结算并清空选牌（只认自己打开的 `targetGroup`，别的界面接管了网格就不碰）。任何读者都不会再看到这份选牌。
  - `ChooseDeckCardsEffect.busyScreen()`：已有网格/设置/手牌选牌界面时不抢占界面，不再覆盖商店删牌网格（也就不会继承它的 `previousScreen`），两个模组选牌也不会互相覆盖。
  - 打开选牌界面时隐藏覆盖层取消按钮：商店的「离开」按钮不会架在选牌界面上把它关掉（「最多 N 张」包含 0 张，点确认即可跳过，无需取消）。
  - 保留 `patches.AbandonedPickPatch`：`AbstractDungeon.reset()` 后清空 `selectedCards` 并调用 `ChooseDeckCardsEffect.forget()`，兜住不带 `closeCurrentScreen` 的整局清理（重开本层 mod、保存并退出、死亡回主菜单）。
- 测试：`PatchContractTest.abandonedPickRegression` 断言 `AbandonedPickPatch` 挂在 `AbstractDungeon.reset` 上并清理/`forget`，`SettleOnClose` 挂在 `AbstractDungeon.closeCurrentScreen` 上、`settle()` 结算并清空，`update()` 用 `busyScreen()` 延后并隐藏取消按钮。

验证：JDK 8 执行 `..\scripts\build.cmd` 通过（`mvn -B clean package`：297 个源文件、148 个补丁目标；`PatchContractTest` 与 30302 项算术检查全绿；`verify.ps1 -CheckJar` 通过，147 唯一替换）。

仍需游戏内验收：商店买下勺子后选 2 张牌——(1) 点界面确认：两张牌去掉「消耗」，金币与删牌价不变；(2) 选中后按 ESC 或点商店「离开」（修复后取消按钮已隐藏，应点不动，确认仍可结算）；(3) 选中后直接「保存并退出」再继续 / 用重开本层的 mod：读档后不出现删牌动画、金币与删牌价不变；(4) 同一商店先买删牌服务再买勺子：勺子选牌正常去掉消耗，商店删牌不受影响；星系仪、星盘选牌走同一路径同样不被吞掉。

## 修复：破碎金冠奖励读档重掷遗物

- 根因：`positionRewards` 把卡牌奖励换成遗物奖励时调用了 `AbstractDungeon.returnRandomRelic`，而战后存档（`SaveFile(POST_COMBAT)`）紧跟在奖励界面 `open()` 之后写入，记录的是掷完之后的状态——遗物 RNG 计数和五个遗物池都已变化。读档时 `setupItemReward` 会重新生成卡牌奖励（原版为此把 `card_seed_count` 回卷到掷卡之前），但遗物 RNG 没有回卷，于是会重新掷一次；之后每次读档都从同一个存档重放同一初始状态，所以只在第一次读档时变一次。
- 修复：`BustedCrown.Roll` 在掷遗物之前快照遗物 RNG 计数与五个遗物池；新增 `BustedCrown$PostCombatSave`（`SaveAndContinue.save` 前缀），只把这两样写回存档（`relic_seed_count` 与 `common/uncommon/rare/shop/boss_relics`），奖励列表和已掷出的遗物不动。读档重放得到同一件遗物，之后的正常遗物掉落仍照常推进 RNG 与池；同一界面内 `positionRewards` 的重复调用（领完金币后的重排）也不会再掷骰，因为卡牌奖励在首次布局时已被替换。
- 测试：`PatchContractTest.reportedRelicRegression` 新增「快照必须早于 `returnRandomRelic`」「存档补丁挂在 `SaveAndContinue.save` 上并按 `post_combat` 生效」「`rewind` 回写六个字段」的契约检查。

验证：JDK 8 执行 `..\scripts\build.cmd` 通过（`mvn -B clean package`：296 个源文件、146 个补丁目标，`PatchContractTest` 与 30302 项算术检查全绿；`verify.ps1 -CheckJar` 通过，147 唯一替换，jar 3.95 MB）。

仍需游戏内验收：战斗结算后带破碎金冠的奖励界面反复读档（菜单读档与退出游戏再进）遗物不变；领取金币/药水后该遗物不变；祈祷轮等多份卡牌奖励与事件奖励界面不出现重复、错位或缺失遗物。

## 英文本地化润色：原版语气、Alpha 类短语修正、Battle Hymn 与 Spirit Shield 层数文本

- 英文卡牌/能力/遗物/关键字/UI 文案按原版句式统一：`Shuffle … into your draw pile`（随机位置）、`Draw !M! cards`、`ALL enemies`、`exit #yCalm`、`Whenever …`、`Gain 1 Orb slot`、`and Retain it/them` 等；删去非原版的 `Every time`、`randomly Upgraded`、`an enemy's` 等说法。
- 阿尔法：`It gains Retain.` 改为与「冥想」一致的 `put a card from your discard pile into your hand and Retain it.`；Alpha 能力文案同步为 `put #b N card(s) … and Retain it/them`。Beta、Evaluate、Vengeance、Steam Barrier 的 *Beta/*Omega/*Insight/*Dazed 由 `Add/put` 改为原版 `Shuffle … into your draw pile`（代码本就是随机位置）。
- `PathToVictory` 英文名改回 `Pressure Points`（与中文「点穴」及原版一致），描述改为 `ALL enemies with *Mark …`。
- 句意修正：Bane（`convert … into Poison` → `apply Poison equal to the unblocked damage`，伤害并未被转化）、Flying Knee（`Weakened` → `Weak`）、Blur（删去多余的 `After you play this card`）、Judgement（its/their 统一）、Rip and Tear（`hand and piles` → `hand, draw pile and discard pile`）、Bouncing Flask（`random enemies` → `a random enemy`）。
- Battle Hymn：`BattleHymnSmitePower` 的 `DESCRIPTIONS` 由 3 项扩为 5 项，层数同时用于消耗手牌数与惩恶数；原来叠加到 2 层以上时描述与代码不符（只说 1 张手牌）。中英文条目同步。
- Spirit Shield：`DESCRIPTIONS` 增加单数项，能力描述按层数显示 `time/times`（原来 1 层显示 `1 times`）。中文条目同步。
- 遗物：Sozu、Busted Crown、Medical Kit、Blue Candle、Girya、Violet Lotus、Strange Spoon、Mark of Pain、Black Blood、Ninja Scroll、Enchiridion、Orrery、Astrolabe、Twisted Funnel 的英文句式修正；Nloth's Gift 名称补回原版撇号 `N'loth's Gift`。
- `verify.ps1`：卡图尺寸检查跳过 `images/omega_reward.png`（64×64，`ART_ASSETS.md` 已注明非卡面），否则 `-CheckJar` 在本机持续失败；该缺口与本次文案改动无关。

验证：JDK 8 执行 `..\scripts\build.cmd` 通过：`mvn -B clean package` 编译 296 个源文件、`PatchContractTest` 全绿；`verify.ps1 -CheckJar` 通过（147 唯一替换），jar 为 3.96 MB。

仍需游戏内验收：英文长文本的卡面换行、Battle Hymn/Spirit Shield 叠加后的能力描述、Alpha 回合结束选牌界面与各遗物提示。

## 修复：灼伤虚无、欧米伽奖励横幅、改动收尾检查

- 灼伤：退回原版效果，**不再默认带虚无**。删除 `BurnEtherealPatch$Ethereal`（`AbstractCard.initializeDescription` 前缀），卡面文案与结算都恢复原版。
- 灼伤 + 虚无：被「切割」等效果加上虚无的灼伤仍按原版在回合结束自动打出并先结算自身伤害；改变的是打出结算：`BurnEtherealPatch$ExhaustInsteadOfDiscard` 在 `UseCardAction` 构造器后缀里为「灼伤且带虚无」的牌写入 `exhaustCard`，于是这次打出把它送进消耗堆而不是弃牌堆。删除原 `DamageBeforeExhaust`：该后缀挂在 `triggerOnEndOfPlayerTurn` 上，而被自动打出的灼伤此时已离开手牌，钩子不会执行，留着只会误导。
- 欧米伽奖励：点开删牌界面时隐藏奖励界面横幅（`CombatRewardScreen` 的随机横幅，例如「好好搜刮！」）。原版在网格界面之上仍绘制该横幅、会盖住删牌界面；取消或确认后奖励界面重开时，原版 `reopen()` 会重新显示横幅。
- 规范：`AGENTS.md` 新增每次改动收尾要求——检查 `ART_ASSETS.md`，新增/改名/删除卡牌、能力或可替换图标时同步对应表格。
- 测试：`PatchContractTest.omegaBurnStrikeRegression` 改为校验灼伤补丁挂在 `UseCardAction` 构造器上且写入 `exhaustCard`，并校验欧米伽奖励 `claimReward` 调用 `hide`。

验证：JDK 8 执行 `..\scripts\build.cmd` 通过（`mvn -B clean package`：296 个源文件、145 个补丁目标；`PatchContractTest` 与 `verify.ps1 -CheckJar` 均通过，147 唯一替换）。

仍需游戏内验收：灼伤本身无虚无、被「切割」加上虚无后先伤害再消耗（不进弃牌堆）；点开欧米伽奖励时横幅消失、取消后奖励界面横幅恢复。

## 反馈修复：护身动画、灼伤虚无、欧米伽奖励、贝塔时序、超光速动画与图标缩放

- 护身：新增 `patches/SmoothReturnToHandPatch`，`CardGroup.moveToHand(AbstractCard)` 前后置补丁保留打出动画结束时卡牌的位置与缩放，回手变为从出牌位置直接滑回手牌，不再瞬移到抽牌堆角落再折返。
- 灼伤：补全上一轮遗漏——灼伤现在**带有虚无**。`BurnEtherealPatch$Ethereal` 在 `AbstractCard.initializeDescription` 前缀为每张灼伤打上 `EtherealMark`（升级后重建文本也不会丢词条）；原有 `DamageBeforeExhaust` 保持先伤害后消耗。
- 欧米伽奖励：拾起后奖励**不消失**，仅当真正选择移除一张牌后才从奖励界面消失（取消返回时仍可再次点击）。奖励图标改为 `anotherspirerework/images/omega_reward.png`（64×64，由你提供；缺失时回退欧米伽卡图）。奖励文案与删牌界面横幅统一为「选择一张牌移除 / Choose a Card to Remove」。
- 贝塔：`BetaPower` 从 `onPlayCard` 改为 `onAfterUseCard`，抽牌结算在打出的无色牌结算之后，与黑暗之拥/猛虎下山同类时机。
- 超越光速：`ExhaustHandStatusesAction` 改为逐张 `ExhaustSpecificCardAction`（重振精神式动画），全部消耗完后再获得能量与抽牌。
- 能力图标缩放：`PowerArtLoaderPatch` 支持只提供 `<名字>_128.png`，自动缩放生成 48px 状态栏图标；仍可分别提供两档。
- 新增 `ART_ASSETS.md`：列出全部 147 张可替换卡图与 28 个能力图标的文件名、尺寸与目录，以及欧米伽奖励图标路径。

验证：JDK 8 执行 `../scripts/build.cmd` 通过（`mvn -B clean package`：146 个补丁目标；`PatchContractTest` 新增灼伤虚无词条、护身回手补丁、贝塔 `onAfterUseCard` 契约检查；`verify.ps1 -CheckJar` 通过，147 唯一替换）。

仍需游戏内验收：护身回手动画、灼伤带虚无先伤害后消耗、欧米伽奖励取消后保留/确认后消失、贝塔抽牌时机、超光速逐张消耗动画、128 图自动缩放效果。

## 观者/无色/蓝/红/绿 卡牌扩充与灼伤、完美打击机制

### 新增替换卡牌（替换表 136 → 147）

- 观者：护身（`Protect`，普通→罕见，2 费，12（16）格挡，打出后回到手牌）；斩破命运（`CutThroughFate`，1 费，9（10）伤害、预见 3（4）、抽 1）；停顿（`Halt`，0 费，5（8）格挡，愤怒：抽 1）；化拳为空（`EmptyFist`，1 费，12（16）伤害并退出姿态）；阿尔法（`Alpha`，技能→能力，1（0）费，将贝塔放入抽牌堆；回合结束从弃牌堆选牌入手并保留）。
- 无色：贝塔（`Beta`，技能→能力，2（1）费，将欧米伽放入抽牌堆；每打出一张无色牌抽 1）；欧米伽（`Omega`，3（2）费，本场战斗结束时可从牌组移除一张牌）。
- 蓝：愁云惨淡（`Doom and Gloom`，攻击→技能，2 费，12（15）格挡并生成黑暗充能球）；超越光速（`FTL`，攻击→技能，1 费，消耗手中所有状态牌，每消耗一张获得 [E] 并抽 1（2）张）。
- 红：自燃（`Combust`，1 费能力，回合结束失去 1 点生命；每当你失去生命时对所有敌人造成 5（7）点伤害；图标显示总伤害，描述显示叠加后的生命损失与总伤害）。
- 绿：铁蒺藜（`Caltrops`，罕见→稀有，3 费奇巧能力，获得 1（2）点敏捷；每当你被攻击时对攻击者造成 4（6）点伤害）。

### 修改已有替换卡牌

- 狂野打击：1 费 12（17）+ 伤口 → 2 费 18（22），改为消耗一张随机手牌。
- 评估：8（11）格挡 + 洞见 → 预见 3（4）+ 洞见。
- 致残毒云：稀有回调为罕见；3 费奇巧，给予所有敌人 4（6）层中毒，不再虚弱与消耗。

### 稀有度单独调整

- 结末（`Conclude`）：罕见 → 普通，`CardRarityPatch` 新增补丁，不占替换数。

### 机制补丁

- 灼伤·虚无顺序：新增 `patches/BurnEtherealPatch`，`AbstractCard.triggerOnEndOfPlayerTurn` 后置补丁在虚无消耗动作之上插入灼伤伤害动作，保证先伤害后消耗。
- 完美打击：新增 `patches/PerfectedStrikePatch`，`PerfectedStrike.countCards` 后置补丁把消耗堆中的「打击」计入伤害；卡面文案不变，不占替换数。

### 欧米伽奖励界面

- 新增 `patches/OmegaRewardTypePatch`（`@SpireEnum` 奖励类型）与 `rewards/OmegaRemovalReward`（`CustomReward`）：每打出一张欧米伽，`powers/OmegaRemovalPower` 计数，主类 `receivePostBattle` 在战后奖励界面加入对应数量的欧米伽奖励；拾起后打开与商店相同的删牌界面（可取消），确认后经 `receivePostDungeonUpdate` 逐帧应用移除（`PurgeCardEffect` + `masterDeck.removeCard`）。
- `receivePostInitialize` 注册 `BaseMod.registerCustomReward` 以支持读档。

### 实现与验证

- 新增 3 个动作（`ExhaustHandStatusesAction`、`ExhaustRandomHandCardAction`、`AlphaDiscardToHandAction`）与 4 个能力（`CombustPower`、`AlphaPower`、`BetaPower`、`OmegaRemovalPower`）；阿尔法弃牌选牌沿用原版弃牌选牌流程并加保留。
- 同步中英 CardStrings/PowerStrings/UIStrings、README 中英表格与数量、`verify.ps1` 断言（147 唯一替换）。
- `PatchContractTest` 增加 `omegaBurnStrikeRegression`：灼伤补丁目标、完美打击补丁目标、欧米伽奖励接线。
- JDK 8 执行 `../scripts/build.cmd` 通过（`mvn -B clean package`：295 个源文件，144 个补丁目标；两个 antrun 测试入口与 `verify.ps1 -CheckJar` 全部通过，147 唯一替换）。

仍需游戏内验收：灼伤带虚无时先伤害后消耗；完美打击计入消耗堆「打击」；欧米伽奖励出现、拾起、取消与读档；阿尔法回合结束选牌与保留；奇巧铁蒺藜/致残毒云丢弃触发；自燃多叠加的伤害与描述；护身回手；超越光速状态牌计数。

## 修复：奇巧触发终结技及同类历史计数效果

- 终结技的原版伤害动作默认当前牌已计入本回合出牌历史，会无条件少算一次攻击。奇巧只调用 `use()`，此前未计入自身，导致本回合打过一张攻击牌时零段伤害、更多时少一段。
- 同类排查确认超光速的抽牌门槛也会少算一张；碎击和重做圣洁会把倒数第二张真实出牌当作「上一张牌」，漏发或误发易伤/能量。
- 新增 `SlyHistoryAction`：仅包装本次奇巧 `use()` 新排入队列的四种已核实历史依赖动作。它们结算时读取临时历史副本（真实历史加当前牌），结束或异常时恢复原列表引用；保留原版动作、视觉效果和条件，不增加真实出牌次数，不触发额外出牌钩子。普通打牌与已有队列动作不经过此适配。
- 飞镖直接按结算时手牌中的技能数计算，无须扣除自身（它是攻击牌）；匕首雨按已有 `multiDamage` 结算，均未发现同类问题。重做的追击、扇舞已改用伤害/姿态条件，不再使用原版「上一张牌」动作。

验证：JDK 8 执行 `..\scripts\build.cmd` 通过（`mvn -B clean package` 与 `verify.ps1 -CheckJar`）。新增 `SlyHistoryRegression` 在无界面替身环境中运行真实四种动作与适配器字节码，覆盖终结技 0/1/多段、超光速普通/升级门槛、碎击/圣洁上一张牌条件、历史引用和内容的正常/异常恢复、已有与无关队列动作隔离；既有算术 30302 项及 141 个补丁目标检查通过，136 个唯一替换保持不变。

未部署或启动游戏；仍需游戏内验收：四张牌获得奇巧后丢弃的效果、普通打出效果，以及奇巧不增加死亡律动/时间扭曲等实际出牌触发。

## 结构整理：本地化职责与生命周期清理（2026-11-14）

- 将字符串、关键词和语言回退流程移到 `util.Localization`，主类的两个 BaseMod 本地化钩子只负责委托；保持英语兜底、当前语言覆盖、普通关键词与命名空间关键词的注册顺序和行为。
- 主类的开局与战后钩子共用 `resetCombatState()`，避免五项战斗标记清理重复维护；小屋子的营火状态仍只在开局重置。
- 在维护参考中补充目录职责，修正替换表数量和新增关键词说明。保留原有卡牌、遗物机制及资源组织。
- 经用户确认，删除 `sendToDevs/logs/SlayTheSpire.log` 空日志、与 BaseMod 依赖逐字节相同的根目录 `basemod/patches/com/megacrit/cardcrawl/core/CardCrawlGame/LoadPlayerSaves.class`，并移除这两项所属的空目录；不影响模组依赖或打包内容。

验证：JDK 8 下执行 `mvn -B package` 通过（272 个源文件，141 个补丁目标；算术回归 30302 项，补丁契约检查通过）；`verify.ps1 -CheckJar` 通过（136 个唯一替换、本地化、资源与打包检查）。未执行 `clean`，未部署或启动游戏。Maven 增量编译自动移除了迁移前的关键词内部类产物，并生成新辅助类的产物。

仍需游戏内验收：中英字符串和印记/奇巧提示、未支持语言的英语回退、战斗结束后与新开局的状态清理、小屋子营火流程。

## 修复：勺子去消耗的牌升级后又显示消耗（2026-11-14）

### 现象

用奇怪的勺子去掉一张牌（如肾上腺素）的消耗后：点升级预览，升级版卡面重新出现「消耗」；在营地实际升级时卡面也会短暂恢复；升级后的卡组/单卡预览里一直显示消耗，但战斗中打出并不消耗。

### 原因

`StrangeSpoon.strip` 只改了卡牌当时的 `rawDescription` 一次。升级预览和营地升级都会调用卡牌自己的 `upgrade()`，把 `rawDescription` 换成 `CardStrings.UPGRADE_DESCRIPTION`（其中仍写着消耗）再 `initializeDescription()`；`exhaust` 标记仍是 false，所以战斗行为不变，只有卡面被重新写回了关键词。读档时 `restorePending` 会再 strip 一次，因此重读存档后显示又恢复正常。

### 修复

- 新增 `patches/SpoonFieldPatch`：用 `SpireField<Boolean>` 在 `AbstractCard` 上给被勺子去掉消耗的牌打标记（与 `util/SlyMark` + `patches/SlyFieldPatch` 同一做法）；`strip` 设置标记，`Copies` 让战斗牌组与效果复制继承。
- `StrangeSpoon$Description` 给 `AbstractCard.initializeDescription` 加前缀：只要牌带标记，重建文本前再次去掉消耗关键词。升级预览、营地升级、牌堆/单卡查看重建文本时都会经过这里，卡面不会再被写回消耗。
- `util.RelicChecks.withoutExhaustText` 收紧为只删「整行只有关键词」的那一行：重启/净化等牌的效果行（` NL 消耗 你所有的状态牌`、` NL Exhaust all Status cards`）不会被误删。
- `PatchContractTest` 断言 `strip` 写入标记、`initializeDescription` 前缀读取标记并调用 `withoutExhaustText`。

验证：`mvn -B clean package`（JDK 8）通过（271 个源文件，141 个补丁目标；`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过（136 个唯一替换）。

仍需游戏内验收：勺子去掉消耗的牌在升级预览、营地升级后卡面都不再出现消耗；升级后的卡组/单卡预览与战斗中行为一致；读档后仍保持；未被勺子选中的牌升级后照常显示消耗。

## 生存者撤回重做，奇巧改由部署发放（2026-11-14）

### 改动

- 生存者（`Survivor`）撤回全部重做，恢复原版：1（0）费，获得 8（11）点格挡、丢弃 1 张手牌；不再出现在卡牌替换表里，卡面与结算都回到原版。
- 部署（`Setup`）接过奇巧：1（0）费，将手牌中的一张牌放到抽牌堆顶部，并且那张牌在本场战斗中获得奇巧；原版「那张牌在被打出前耗能为 0」随之取消。
- 奇巧的其余规则（丢弃时自动打出、关键词行、结束回合中断队列）不变。

### 实现

- 新增 `cards/green/Setup`，沿用原版 `Setup` 的 ID、罕见品级与 `green/skill/setup` 图片；`use()` 只排入 `actions/SetupSlyAction`。
- 新增 `actions/SetupSlyAction`：沿用原版 `SetupAction` 的选牌流程（手牌只有 1 张时直接选中，不弹界面），选中的牌先 `SlyMark.apply` 加上奇巧，再用 `CardGroup.moveToDeck(card, false)` 放到抽牌堆顶部；不再设置 `freeToPlayOnce`。
- 删除 `cards/green/Survivor` 与只服务于它的 `actions/ApplySlyAction`；`CardSwapPatch.replacements()` 的对应项换成 `Setup`，仍是 136 个唯一替换。
- 同步中英 `CardStrings`（键改为 `anotherspirerework:Setup`）、README 两张表、`requirements.txt` 第 32 项；`PatchContractTest` 的替换项与行为断言改为 `Setup` 与 `SetupSlyAction`。

验证：`mvn -B clean package`（JDK 8）通过（270 个源文件，140 个补丁目标；`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过（136 个唯一替换）。

仍需游戏内验收：部署选中的牌出现在抽牌堆顶部、卡面第一行带奇巧，抽回后再丢弃按奇巧结算；手牌只有 1 张时直接生效；升级后耗能为 0；生存者恢复原版格挡/弃牌与升级后 0 费；卡组、图鉴与旧存档里的 `Survivor` 显示原版内容，不再有奇巧相关文本。

## 奇巧结算队列在按下结束回合时中断（2026-11-14）

### 改动

- 按下「结束回合」后，奇巧（`Sly`）还没开始结算的牌不再结算：按钮点击、长按和绑定的结束回合键最终都走 `EndTurnButton.disable(true)`，此时把动作队列里剩余的 `SlyPlayAction` 移除；随后仍在队列里的丢弃（例如排在结束回合之前的 `DiscardAction`）也不会再触发奇巧，直到下个回合开始。
- 已经开始的结算不受影响：一张奇巧牌的 `use()` 会在一次调用里把整张牌的效果排进队列，所以中断丢掉的只是尚未开始的整张牌，不会把已排入的伤害/格挡/抽牌切一半。

### 实现

- `actions/SlyPlayAction`：新增静态标记与 `interrupt()`（置位并遍历 `AbstractDungeon.actionManager.actions` 删除 `SlyPlayAction`）、`resume()`（下个回合恢复）、`interrupted()`（供丢弃钩子判断）；`update()` 在真正结算前再读一次标记，覆盖「队列刚把这张牌交给 `currentAction`、玩家就在同一帧按下结束回合」的窗口。
- `patches/SlyPatch`：新增 `$EndTurn`（`EndTurnButton.disable(boolean)` 后缀，`isEnemyTurn` 时中断）与 `$NewTurn`（`EndTurnButton.enable()` 后缀，恢复）；`$Discard` 在 `interrupted()` 为真时直接返回，能力牌的 `playNow()` 路径也一并跳过——否则那张牌已经被移出弃牌堆，却不会有 empower 动画。
- `PatchContractTest` 增加断言：中断要遍历队列并删除、丢弃钩子要读 `interrupted()`、两个新补丁分别调用 `interrupt` / `resume`。

验证：`mvn -B clean package`（JDK 8）通过（270 个源文件，140 个补丁目标；`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过（136 个唯一替换）。

仍需游戏内验收：奇巧牌连续触发时按「结束回合」，剩余奇巧牌不再结算、回合立刻进入敌方回合；中断后同回合里排在前面的丢弃不再把奇巧队列接起来；下一回合再丢弃奇巧牌仍正常结算；已经排入的伤害/格挡动画正常播完，不会出现卡牌停在半空或能力牌从弃牌堆消失。

## 修复：奇怪的勺子选牌只列消耗牌、战斗内 SL 后战斗牌组仍消耗（2026-11-14）

### 现象

1. 拾起奇怪的勺子时，选牌界面列出整个牌组，不消耗的牌也能选中，等于白花一次选择。
2. 战斗内保存并重新读取后，卡组界面里那两张牌确实已经没有消耗，但重新开始的战斗里它们依旧消耗。

### 原因

- **选牌界面**：`effects/ChooseDeckCardsEffect.group()` 的 `REMOVE_EXHAUST` 分支直接返回 `player.masterDeck`，没有按消耗关键词过滤。
- **读档顺序**：BaseMod 在 `CardCrawlGame.loadPlayerSave` 返回后调用自定义存档字段的 `onLoad`，此时 `masterDeck` 刚重建、还没进入地牢；战斗牌组是稍后在地牢构造器里由 `player.preBattlePrep()` → `drawPile.initializeDeck(masterDeck)` 复制出来的。原实现把去消耗留到下一帧的 `receivePostDungeonUpdate`，复制已经完成；`Copies` 只在复制那一刻按源牌判定，复制品于是保留消耗，只有卡组界面里的永久牌组被改掉。

### 修复

- `effects/ChooseDeckCardsEffect` 的勺子分支改为 `exhaustChoices()`，只列出 `AbstractCard.exhaust` 为真的牌；列出的仍是永久牌组里的原对象，选中的就是那张牌。判定只看机制标记，不搜描述文本，所以狂乱撕扯这类文字里提到消耗、自己却不消耗的牌不会被列出。
- `relics/StrangeSpoon.onLoad` 读完张数立刻调用 `restorePending()`，在地牢构造/战斗准备之前把永久牌组改好，战斗牌组复制时经 `Copies` 继承；`receivePostDungeonUpdate` 里的每帧调用保留为兜底。
- `PatchContractTest` 新增 `onLoad → restorePending`、`group → exhaustChoices → hasExhaust` 以及 `hasExhaust` 读取 `exhaust` 字段的断言，防止以后又把过滤或恢复时机丢掉。

验证：`mvn -B clean package`（JDK 8）通过（270 个源文件，138 个补丁目标；`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过（136 个唯一替换）。

仍需游戏内验收：选牌界面只显示带消耗的牌；确认过的两张牌在卡组界面与战斗内抽到时都不再消耗；战斗内保存并读取后，战斗内的这两张牌也不再消耗；已去消耗的牌不会再次出现在勺子选牌界面；牌组里没有带消耗的牌时不弹出空界面。

## 必备工具触发时闪烁（2026-11-14）

### 改动

- 必备工具（`powers/SlyToolsPower`）：打出还没有奇巧的技能牌时让能力图标闪一下，作为「刚加上奇巧」的反馈；已经带奇巧的技能牌（快斩、闪躲翻滚等）打出时不闪。

### 实现

- 在 `onPlayCard` 里改用 `SlyMark.ensure(card)`，它返回这张牌是否真的变了（旗标或关键词行有改动才重建文本），闪烁和 `initializeDescription()` 都挂在这个返回值上，所以闪动只对应「本次新加奇巧」，不是每次出牌都给反馈。
- 调用 `flashWithoutSound()`：原版 `flash()` 会额外播一次「获得能力」音效，而技能牌一回合可能打出多张，所以用静音版；闪烁本身与原版触发反馈一致（`FlashPowerEffect`），图标沿用原版 `tools` 区域（原版必备工具也是靠这个区域每回合闪烁）。
- `PatchContractTest` 的 `SlyToolsPower` 断言改成 `ensure` + `initializeDescription` + `flashWithoutSound`，防止以后又变成无条件闪烁或彻底无反馈。

验证：`mvn -B clean package`（JDK 8）通过（270 个源文件，138 个补丁目标；`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过（136 个唯一替换）。

仍需游戏内验收：打出必备工具后，只有没有奇巧的技能牌会让图标闪一下；已经带奇巧的技能牌打出时没有任何闪烁；同一张技能牌第二圈再打出时也不再闪；一回合连打多张未标记技能牌时闪光不会显得杂乱。

## 生存者选牌只提供没有奇巧的牌（2026-11-14）

### 改动

- 生存者（`actions/ApplySlyAction`）只让没有奇巧的手牌进入选牌界面：已有奇巧的牌在界面打开期间暂时移出手牌，选完后放回，界面不再显示选了也没有效果的牌。
- 可选的牌只剩本次应加的张数（生存者为 1 张）时不再弹出界面，直接为其添加奇巧。
- 手牌全部已有奇巧时不触发该效果，只结算格挡，也不会弹出一个无牌可选的界面。

### 实现

- 沿用原版 `ArmamentsAction` / `DualWieldAction` 的过滤方式：把不能选的牌从 `hand.group` 移除并记在 action 字段里，界面关闭后在 `returnCards()` 用 `addToTop()` 放回并 `refreshHandLayout()`。
- 选牌界面只渲染 `AbstractDungeon.player.hand`，且界面打开期间 `AbstractRoom` 不更新动作队列（`!isScreenUp` 才 `actionManager.update()`），所以移除发生在界面打开前、放回发生在动作恢复后，两者不会和选中的牌互相覆盖；手牌为空或全部已有奇巧时都不会调用 `open()`。
- `PatchContractTest` 的 `ApplySlyAction` 断言加入 `isSly`、`removeAll`，防止以后又把已有奇巧的牌塞进选牌界面。

验证：`mvn -B clean package`（JDK 8）通过（270 个源文件，138 个补丁目标；`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。

仍需游戏内验收：手牌里已有奇巧的牌（五张重做牌、必备工具打出过的技能牌、上回合生存者加过的牌）不出现在选牌界面；只剩 1 张没有奇巧时直接加关键词、不弹界面；全部已有奇巧时只获得格挡；选中的牌留在手里且关键词在第一行。

## 修复：隐秘打击打出时仍要求选择目标（2026-11-13 深夜）

### 现象

隐秘打击的卡面写「对生命值最低的敌人造成伤害」，但实际打出时仍要先点一个敌人，点了以后效果又不按选择结算。

### 原因

`cards/green/SneakyStrike` 的构造器用了 `CardTarget.ENEMY`，原版据此在出牌前要求玩家指定目标；而 `use()` 自己用 `weakestMonster()` 挑生命值最低的敌人，玩家的选择被忽略。

### 修复

- 目标改为 `CardTarget.ALL_ENEMY`：原版里不要求选目标的攻击牌（回旋镖等）都用它，打出时 `useCard()` 传入 `null` 目标，`use()` 仍按最低生命值自行选敌。
- `PatchContractTest` 断言该卡构造器读取 `CardTarget.ALL_ENEMY`，防止以后又退回需要选目标的 `ENEMY`。

验证：`mvn -B clean package`（JDK 8）通过（270 个源文件，138 个补丁目标；`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。

仍需游戏内验收：手牌中的隐秘打击不再要求选择目标、可直接打出；伤害确实落在生命值最低的敌人；被奇巧丢弃自动打出时目标与伤害不变。

## 修复：奇巧丢弃能力牌时「飞入角色」动画被打断（2026-11-13 深夜）

### 现象

奇巧能力牌被丢弃时，卡牌先飞向弃牌堆，半路被 `empower` 动画接管，出现两段动画互相拉扯／卡顿。

### 原因

奇巧在 `AbstractCard.triggerOnManualDiscard()` 触发，而原版 `DiscardAction` 在此之前已经调用 `moveToDiscardPile()`：卡牌已加入弃牌堆，并启动了一个飞向弃牌堆的 `Soul`。`SlyPlayAction` 随后把牌从弃牌堆移除并 `hand.empower()`，但旧的弃牌 `Soul` 仍在更新；它发现卡牌不在弃牌堆后会判定完成并 `teleportToDiscardPile()`，于是两个 `Soul` 同时驱动同一张牌。

### 修复

`patches/SlyPatch$Discard` 对能力牌同步处理：

- `souls.remove(card)` 取消刚启动的弃牌 `Soul`；
- 从 `discardPile` 移除（能力牌本来就不该进入弃牌堆）；
- `lighten(true)` 撤销 `moveToDiscardPile` 的变暗；
- 同步调用 `actions/SlyPlayAction.playNow(card)`，让 `hand.empower()` 立即从手牌位置开始唯一的「飞入角色」动画。

普通攻击／技能牌仍排队结算，原有弃牌动画不变。`PatchContractTest` 增加 `playNow`、`remove`、`lighten` 断言，原有的 `empower`／`moveToExhaustPile` 等自动打出契约不变。

验证：`mvn -B clean package`（JDK 8）通过（138 个补丁目标；`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。

仍需游戏内验收：给能力牌打上奇巧后丢弃，是否恢复为单段「飞入角色后消失」；普通攻击／技能牌的弃牌与结算不受影响。

## 新增关键词「奇巧」与猎手弃牌牌重做（2026-11-13 晚）

### 关键词

- 新增关键词「奇巧（`Sly`）」：当这张牌从你的手牌中被丢弃时，触发此牌的效果。关键词写入中英 `Keywords.json`，并在 `AnotherSpireRework.loadKeywords` 里同时按普通词注册进 `GameDictionary`，卡面文本直接用「奇巧 / Sly」就能高亮并显示提示。
- `util/SlyMark` 负责加关键词：标记记在卡牌实例上（`SpireField`），关键词行写在 `rawDescription` 第一行；文本被重建时由 `patches/SlyPatch$Description` 补齐。冻结之眼给打击/防御加的「虚无」也改到第一行（`util/EtherealMark`），小刀重建文本时同样把两个关键词行都补在最前面。

### 卡牌（猎手）

- 生存者：1（0）费，获得 6 点格挡；选择 1 张手牌，使其在本场战斗中获得 奇巧（`actions/ApplySlyAction`）。
- 快斩：3 费，奇巧；对所有敌人造成 8（11）点伤害。
- 闪躲翻滚：3 费，奇巧；获得 4（5）点格挡 2 次。
- 本能反应（`Reflex`）：3 费，奇巧；抽 2（3）张牌。
- 战术大师（`Tactician`）：3 费，奇巧；获得 [E]（[E][E]）。
- 隐秘打击（`Underhanded Strike`）：3 费，奇巧；对生命值最低的敌人造成 16（20）点伤害，攻击特效改用观者的打击（`BLUNT_LIGHT`）。
- 必备工具（`Tools of the Trade`）：2（1）费能力牌；你打出的技能牌在本场战斗中获得 奇巧（`powers/SlyToolsPower`）。

### 实现

- `patches/SlyPatch$Discard`：`triggerOnManualDiscard()` 之后，带奇巧的牌排队 `actions/SlyPlayAction`。结算按自动打出：不耗能、单体随机目标、群体按每个敌人重算、X 取当前能量、能力牌移出战斗、带「消耗」的进消耗堆；不触发死亡律动与时间扭曲。费用 -2（不能被打出）的牌不执行 `use()`。
- 删除 `actions/DiscardAndPlayAction`（生存者不再丢弃），它的自动打出逻辑移入 `SlyPlayAction`。
- `CardSwapPatch` 替换表 132 → **136**（新增 本能反应、战术大师、隐秘打击、必备工具）；`verify.ps1`、README 中英、AGENTS 与本文的硬规则同步更新。

验证：`mvn -B clean package`（JDK 8）通过（138 个补丁目标；`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过（136 个唯一替换）。

仍需游戏内验收：奇巧在丢弃时按自动打出结算的时机与数字；生存者选牌后关键词是否出现在第一行并在重新抽到时保留；必备工具把打出的技能牌标记后，回收再丢弃是否触发；隐秘打击对最低生命敌人的目标与「咚咚咚」特效；冻结之眼与小刀的第一行关键词排版。

## 修复：生存者丢弃不能被打出的牌时重复结算（2026-11-13）

### 现象

生存者丢弃 本能反应+（`Reflex`）时抽出 6 张牌，而卡面写的是 3 张。

### 原因

「丢弃的牌视为打出」对每张牌先执行丢弃钩子 `triggerOnManualDiscard()`（本能反应抽 3 张），再调用该牌的 `use()`。原版 `Reflex` 是「不能被打出」的牌（费用 -2），它的 `use()` 是随机打出时的兜底，内容同样是抽 `magicNumber` 张；两条结算叠加就是 3 + 3 = 6。

原版生存者只会丢弃、不会调用 `use()`，所以原版不会复现；这是模组「视为打出」改动的结算问题。

### 修复

- `actions/DiscardAndPlayAction.discardAndPlay()`：丢弃钩子与 `incrementDiscard` 照旧执行；之后若牌的费用为 -2（不能被打出），只保留丢弃钩子的结算并直接返回，不再调用 `use()`。快斩、闪躲翻滚、战术大师等同样不能被打出的牌，效果本来就写在丢弃钩子里，行为不变。
- `PatchContractTest` 补充断言：`discardAndPlay` 必须读取 `cost`，防止以后去掉这个判断。

验证：`mvn -B clean package`（JDK 8）通过（261 个源文件，136 个补丁目标，`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。

仍需游戏内验收：生存者丢弃 本能反应+ 只抽 3 张；丢弃 快斩、闪躲翻滚、战术大师以及状态/诅咒牌时，结算与之前一致。

## 修复：生存者丢弃的群体牌按每个敌人的易伤/缓慢结算（2026-11-13）

### 现象

生存者丢弃的牌按「丢弃时卡面上的数字」结算：敌人身上的易伤、缓慢等目标状态（正常打出时把牌拖到敌人身上、卡面数字才会变化的那类修正）不起作用，群体攻击尤其明显。

### 原因

卡面数字来自 `AbstractCard.applyPowers()`，只含玩家侧修正（力量、虚弱、姿态、遗物等）。目标侧的修正走 `AbstractCard.calculateCardDamage(target)`：每个目标的能力用自己的 `atDamageReceive` / `atDamageFinalReceive` 改写伤害，易伤 ×1.5、缓慢每层 +10% 都在这里。原版 `AbstractPlayer.useCard()` 在 `use()` 前按真正目标调用一次 `calculateCardDamage`；群体牌的目标是 null，会走多目标分支，把每个敌人的修正写进 `multiDamage`。

生存者的 `DiscardAndPlayAction` 只对 `CardTarget.ENEMY` 调用了 `calculateCardDamage(随机敌人)`，其余牌只有 `applyPowers()`，所以群体牌的 `multiDamage` 里没有目标侧修正。单体攻击此前已经是按随机敌人重算的，不受影响。

### 修复

- `actions/DiscardAndPlayAction.play()`：`CardTarget.ALL_ENEMY` 的牌在 `applyPowers()` 之后补一次 `calculateCardDamage(null)`，与原版 `useCard()` 对群体牌的处理一致。
- `cards/green/QuickSlash.triggerOnManualDiscard()`：快斩的丢弃群体伤害改用 `calculateCardDamage(null)`，否则它的 `multiDamage` 同样只有玩家侧修正。
- `PatchContractTest`：断言 `play` 读取 `ALL_ENEMY`；快斩的丢弃钩子调用 `calculateCardDamage` 且不再只调 `applyPowers`。

验证：`mvn -B clean package`（JDK 8）通过（261 个源文件，136 个补丁目标，`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。

仍需游戏内验收：顺劈斩、匕首雨、旋风斩等群体牌丢弃时，对易伤/缓慢敌人按各自状态结算（数字与拖出时一致）；单体攻击与未受状态影响的敌人不变；快斩丢弃伤害按每个敌人结算。

### 遗留限制

- 随机目标的牌（飞剑回旋镖、狂乱撕扯等）在 `use()` 内部挑目标，出牌前只能算一个数，与原版相同；要做到逐次命中各自结算得拦截伤害管线，代价大，也容易把普通出牌的修正算两遍。
- 「视为打出」绕过了 `UseCardAction`（为了不触发死亡律动/时间扭曲），所以「打出牌之后」的能力钩子（例如缓慢层数 +1）不会因为这张牌触发；这里修的是伤害按敌人当前状态结算，不是缓慢层数增长。

## 第十五批：灵体外质改为扣钱与加费同一步结算（2026-11-07）

### 现象

持有灵体外质时，有时金币照扣（每回合 5 金币），当回合能量却没有增加；据报告，在一次「付不起 5 金币」的回合之后尤其像是不再加费。

### 原因

`atTurnStart` 先同步调用 `loseGold(5)`，再用 `addToBot(new GainEnergyAction(1))` 把加费排进动作队列。扣钱立即发生，加费要等队列轮到它：两者不是一步，队列里排在它前面的动作一旦结束战斗（`DamageAction` 等会调用 `clearPostCombatActions`，其中只保留治疗、格挡、出牌与伤害动作，`GainEnergyAction` 会被清掉），或者队列被读档清空，就留下「钱扣了、费没加」。此外该遗物此前没有 `flash()`，即使结算了也看不出来。

### 修复

- 新增嵌套动作 `relics/Ectoplasm$PayForEnergy`：在同一个 `update()` 里完成「金币够 5 → 扣 5 → 立刻加 1 能量」。加费按 `GainEnergyAction` 的三步（`player.gainEnergy`、`actionManager.updateEnergyGain`、手牌 `triggerOnGainEnergy`）原样执行，不再等待后续动作。
- `atTurnStart()` 只负责把该动作排入队列；金币在动作执行时判定，不足 5 就什么都不做，不会出现只扣钱的情况。
- 触发时调用 `flash()`，玩家能看见遗物确实结算了。
- 契约测试同步：检查 `GOLD_COST = 5`、`atTurnStart → PayForEnergy`、`update → loseGold/gainEnergy/flash`、`gainEnergy → gainEnergy/updateEnergyGain/triggerOnGainEnergy`。

验证：`mvn -B clean package`（JDK 8）通过（261 个源文件，134 个补丁目标，`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。
仍需游戏内验收：金币至少 5 的回合开始扣 5 金币、能量比上限多 1（如 4/3）并且遗物闪光；金币不足 5 的回合既不扣钱也不加费；长战斗或处决回合不再出现「只扣钱」。

## 第十六批：冻结之眼的虚无改为跟随卡面文本构建，并让战斗中的牌组查看同步显示（2026-11-08）

### 现象

持有冻结之眼进入战斗后，打击／防御的卡面仍然看不到「虚无」，战斗中的牌组查看同样没有这一行；回合结束时它们依旧会被消耗。

### 原因

- 关键词只在开战那一刻被追加一次到 `rawDescription`。卡面文本只要被重建过一次（查看牌堆／牌组、重新构建描述的界面、战斗中新造的副本），这次追加就不会再出现在卡面上——小刀的文案由 `ShivDescriptionPatch` 每次在 `initializeDescription` 里重建，而打击／防御只做了一次性写入。
- 玩家牌组（`masterDeck`）从第十四批起完全不被写入，所以战斗中打开的牌组查看永远看不到关键词。

### 修复

- `util/EtherealMark` 的三个操作改成幂等，重复调用不会出现两行关键词：
  - `ensure` 只写入 `isEthereal` 与关键词行、不刷新文本，供正在构建卡面的调用方使用；
  - `apply` = `ensure` + 刷新文本（开战扫描、战斗中新造的牌、切割）；
  - `show` / `hide` 只在文本里加／去关键词行，供牌组查看使用。
- `relics/FrozenEye$Description`：给 `AbstractCard.initializeDescription` 加前缀，战斗内持有冻结之眼时，所有打击／防御在构建卡面文本前都会补上关键词行；牌组里的牌排除在外（它们只显示文本，不被标记为虚无）。
- `relics/FrozenEye` 新增 `atBattleStart()`：标记各牌堆（与 `preBattlePrep` 补丁重复，但幂等），并让牌组里的打击／防御在战斗期间显示关键词；新增 `onVictory()`：战斗结束把牌组恢复原样。牌组只写文本、不置 `isEthereal`，而存档只保存卡牌 ID、升级次数与 `misc`，所以运行时文本不会进存档，读档也不会重复。
- 保留开战扫描、战斗中新造牌的构造补丁与回合结束兜底。

### 验证

主类与测试类由本机 Maven 编译，两个测试类用《杀戮尖塔》自带的 Java 8 运行：`SaturatingMathTest`（30302 项）与 `PatchContractTest`（136 个补丁目标，含新增的 `FrozenEye$Description` 与冻结之眼／`EtherealMark` 调用链断言）全部通过；`scripts/verify.ps1 -CheckJar` 通过（132 个唯一替换等）。

本机现在没有 JDK 8 的 `javac`，`mvn package` 的 antrun 测试步骤在新 JDK 上会因 javassist 的已知限制失败（见 AGENTS.md），因此打包时用 `-Dmaven.antrun.skip=true`，再按 antrun 同样的替换补上 `ModTheSpire.json` 的描述。

### 仍需游戏内验收

战斗中的手牌、抽牌堆查看与牌组查看三处打击／防御都显示「虚无」；回合结束被消耗；战斗结束后牌组查看不再显示；连续读档不出现两行「虚无」；失去冻结之眼后下一场战斗不再生效。

## 第十四批：冻结之眼改为只标记战斗中的打击/防御（2026-11-07）

### 现象

持有冻结之眼时，读档继续本局后，牌组查看与战斗中的初始打击/防御卡面都不显示「虚无」，但回合结束时仍会被消耗；同一牌组里的灵体（Apparition）等原生虚无牌文字正常。

### 原因

虚无原本在“拾取遗物”和“构造卡牌”这两个一次性时机写进卡面。读档时 `CardCrawlGame.loadPlayerSave` 先重建牌组（`masterDeck` 里的卡先构造），再用 `instantObtain(..., callOnEquip = false)` 还原遗物：牌组里的打击/防御构造时遗物还不存在，还原遗物又不会触发 `onEquip()`，两条写入路径都不满足，牌组里没有任何一步补上文字；这类写在牌组里的运行时状态本身也不会进存档。

### 修复

改为只在战斗内生效，牌组保持原样，不再需要读档补偿：

- `relics/FrozenEye$CombatStart`：`AbstractPlayer.preBattlePrep()` 之后，把本场战斗各牌堆（抽牌堆/手牌/弃牌堆/消耗堆）里的初始打击、防御标记为虚无并补上关键词行。战斗牌都是开战时从牌组复制出来的，标记这些复制品即可。
- `relics/FrozenEye$NewCards`：战斗中新建的打击/防御（例如随机攻击牌生成）同样补标记；战斗外构造的牌不再被改动，牌组查看也不会出现“读档后就消失”的文字。
- `relics/FrozenEye$EndOfTurn`：保留兜底，漏标记的牌仍在回合结束时被消耗。
- 删除遗物拾取/失去时的牌组文本同步（`onEquip`/`onUnequip`、`markEverywhere`、`removeFrozenEye`）以及上一版新增的读档同步与描述重建补丁；`util/EtherealMark` 回到“标记 + 补关键词行 + 刷新文本”。
- 契约测试同步：补丁目标加入 `FrozenEye$CombatStart`，并检查开战标记、战斗内构造、回合结束兜底三条调用链。

验证：`mvn -B clean package`（JDK 8）通过；`verify.ps1 -CheckJar` 通过。
仍需游戏内验收：商店买到冻结之眼后存档退出→继续，下一场战斗的打击/防御都显示「虚无」并在回合结束被消耗；牌组查看不再显示「虚无」（设计如此，牌组不被写入）；失去遗物后下一场战斗不再生效；连续读档不出现两行「虚无」或重复消耗。

## 第十三批：强制选牌界面在可选牌不足时跳过（2026-11-07）

### 秘密武器 / 秘密技法：界面显示张数，可选牌不多于应选时自动全部取出

- **改动**：从抽牌堆中选择 1（2）张攻击/技能牌时，若抽牌堆中符合条件的牌不多于应选张数，则不再弹出选牌界面，直接全部放入手牌；需要手动选择时，界面标题按实际张数显示「选择n张牌。」，不再沿用原版固定的「选择一张攻击牌。」/「选择一张技能牌。」（升级后实际要选 2 张，原文案与效果不符）。
- **实现**：新增 `actions.TypeFromDeckToHandAction`，`SecretWeapon` / `SecretTechnique` 的 `use()` 改用它并传入卡牌类型与 `magicNumber`，取代原版 `AttackFromDeckToHandAction` / `SkillFromDeckToHandAction`。筛选、打乱与取牌照原版：`drawPile` 中按类型收集并用 `addToRandomSpot` 排布；`size <= amount` 时逐张走原版单张取牌的动画分支（手牌满 `BaseMod.MAX_HAND_SIZE` 时改入弃牌堆并提示），否则打开 `gridSelectScreen` 并要求选满 `amount` 张。标题取本模组 `UIStrings` 新条目 `DeckToHand`：中文「选择」+张数+「张牌。」，英文按单复数取 `card.`/`cards.`。
- **兼容**：未升级（1 张）与升级（2 张）走同一动作；抽牌堆没有对应类型时仍由卡牌的 `canUse` 拦截。

### 生存者：手牌不多于应选张数时直接丢弃

- **改动**：手牌数量不多于本次应弃张数（生存者为 1）时，不再弹出手牌选择界面，直接按原逻辑丢弃并结算。
- **实现**：`actions.DiscardAndPlayAction` 在打开选择屏前判断 `hand.size() <= amount`；成立则遍历手牌副本逐张调用原有的 `discardAndPlay()`（弃牌钩子、随机目标、能力牌 `empower` 等规则不变），随后刷新手牌布局并重算能力。其它强制选牌的牌（投掷匕首、独门技术、全神贯注、斗篷与匕首、深谋远虑等）本来就由原版 `DiscardAction` / `ExhaustAction` / `PutOnDeckAction` 在可选牌不足时自动结算，本次不改。

### 切割：选牌提示去掉重复的「选择」

- **现象**：手牌选择屏会自己拼出「选择 2 张牌来」+ 提示语，而 `AddEtherealToHandAction` 传入的提示语本身又以「选择要添加虚无的手牌。」开头，界面显示成「选择 2 张牌来选择要添加虚无的手牌。」；英文同样出现两个 Choose（「Choose 2 Cards to Choose cards to make Ethereal.」）。
- **修复**：切割的扩展文案改为动词短语「为其添加虚无。」/「make them Ethereal.」，界面显示「选择 2 张牌来为其添加虚无。」/「Choose 2 Cards to make them Ethereal.」。该扩展文案只被这个选牌动作使用，卡面文案不变。

验证：`mvn -B clean package`（JDK 8）通过（261 个源文件，130 个补丁目标，`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。
仍需游戏内验收：秘密武器/技法升级后还剩 3 张以上可选牌时标题显示「选择2张牌。」、只剩 2 张时直接全部取走；生存者手牌只剩 1 张时直接丢弃并结算，不再弹窗；切割选牌提示显示「选择 2 张牌来为其添加虚无。」。

## 第十二批：斗篷与匕首改动手牌、生存者/切割新增、稀有度调整（2026-11-07）

### 斗篷与匕首：改为消耗 1 张手牌并加入小刀

- **改动**：1（0）费，获得 2 点格挡；选择手牌中的 1 张牌消耗；将 1 张小刀加入你的手牌。稀有度普通 → 罕见。
- **实现**：`use()` 依次执行原版 `GainBlockAction`、`ExhaustAction(1, false, false, false)` 与 `MakeTempCardInHandAction(new Shiv(), 1)`。消耗走原版 `moveToExhaustPile`，照常触发被消耗牌的消耗效果、遗物/能力的 `onExhaust` 与盛怒计数；手牌只有 1 张时原版 `ExhaustAction` 直接消耗、不弹选择屏，手牌为空时只加入小刀。小刀最后加入，因此不会被本次消耗选中；持有主现实（`MasterRealityPower`）时小刀仍升级（`MakeTempCardInHandAction` 内处理）。`actions.TransformHandCardsToShivsAction` 已无调用方，随该改动删除；更早的 `TransformDrawPileToShivsAction` 同样已删除。
- **升级**：只剩费用 1 → 0（`upgradeBaseCost(0)`），格挡固定 2，消耗与小刀数量不变。

### 生存者：丢弃的牌视为打出

- **改动**：2（1）费，获得 6 点格挡；丢弃 1 张牌，该牌视为打出。仍是初始牌（`BASIC`），稀有度不变。
- **实现**：新增 `actions.DiscardAndPlayAction`，照原版 `DiscardAction` 弹手牌选择屏；选中的牌先 `triggerOnManualDiscard()`、`GameActionManager.incrementDiscard(false)`，再直接调用该牌的 `use()`（非能力牌在这之前先 `moveToDiscardPile`）：
  - 走弃牌钩子而不是 `UseCardAction`，所以**不触发死亡律动（Beat of Death），也不计入时间扭曲（Time Warp）**；
  - 需要目标的牌用 `AbstractDungeon.getRandomMonster()` 随机选敌，`applyPowers()` + `calculateCardDamage()` 后结算；没有存活敌人时跳过；
  - 群攻牌靠 `applyPowers()` 填好的 `multiDamage` 结算，与被丢弃的牌是否还在手牌无关；
  - X 费牌按原版自动打出处理（与精炼混沌、浩劫等一致）：`energyOnUse` 取当前能量，`freeToPlayOnce`/`isInAutoplay` 置真，所以 X = 当前能量且不消耗能量（此前 `energyOnUse` 为 0，X 费牌等于没有效果）；化学物X 的 +2 仍由牌自身的 X 费结算添加；
  - 非能力牌带 消耗 关键词的（`exhaust` 或 `exhaustOnUseOnce`）在按打出结算后移入消耗堆——与 `UseCardAction` 的判定一致，会触发该牌的 `triggerOnExhaust`、遗物/能力的 `onExhaust`，也因此计入盛怒的「本回合消耗过牌」；不带 消耗 的非能力牌留在弃牌堆；
  - 能力牌走原版 `UseCardAction` 的能力分支（只调用 `hand.empower()`，不触发 `onUseCard`/`onAfterUseCard`）：不进入弃牌堆或其它牌堆，播放原版能力牌打出的 whoosh 动画后移出本场战斗，之后抽不到、也不能再打出；带 消耗 的能力牌同样按原版忽略消耗。此前能力牌会作为普通牌留在弃牌堆，可以被反复抽到并再打一次；
  - 该牌自身的「被丢弃时」效果（快斩、闪躲翻滚、本能反应等）仍照常触发，之后才按打出结算。
- **范围**：只有生存者丢弃的那 1 张牌按打出结算；其它弃牌动作（全神贯注、投掷匕首、独门技术、全力攻击等）行为不变。

### 切割：新增

- **改动**：1 费，造成 9（12）点伤害；选择手牌中的 2 张牌，为其添加 虚无 。稀有度普通 → 罕见（原版为普通）。
- **实现**：新增 `actions.AddEtherealToHandAction` 与 `util.EtherealMark`。`EtherealMark` 置 `isEthereal = true` 并把本地化的 虚无 关键词行追加到 `rawDescription` 后 `initializeDescription()`；关键词必须是独立词（中文用「 。」分隔），这条规则原本只写在冰封之眼里，现在提取成 `EtherealMark`，冰封之眼改为委托它，行为不变。小刀的文案由 `ShivDescriptionPatch` 每次重建，那处 prefix 也改成在 `isEthereal` 时补上关键词行，否则被加上 虚无 的小刀看不到关键词。选中的牌在添加 虚无 后用 `hand.addToTop()` 放回手牌——原版选牌屏会把牌移出 `hand` 放进 `selectedCards`，不手动归还就会在关闭界面清空 `selectedCards` 时直接消失。手牌不足 2 张时按其数量全部添加。

### 稀有度调整

- `cards/green/Catalyst`：普通 → 罕见；`cards/green/RiddleWithHoles`：罕见 → 普通。
- 新增 `patches.CardRarityPatch`：全力攻击（`AllOutAttack`）、冲刺（`Dash`）、无尽苦痛（`EndlessAgony`）在构造函数 postfix 里把 `rarity` 改成普通。这三张不改效果，因此不进 `CardSwapPatch`；卡池、商店价格与图鉴都读原型的 `rarity` 字段，所以不需要重建卡池。
- 替换表 130 → **132**（生存者、切割），`verify.ps1`、README 中英与本文的硬规则同步更新。

验证：`mvn -B clean package`（JDK 8）通过（260 个源文件，130 个补丁目标，`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。
仍需游戏内验收：斗篷与匕首的消耗选牌界面（手牌 1 张时直接消耗）、消耗触发 onExhaust/盛怒与之后小刀的位置/牌面；生存者丢弃攻击牌、技能牌、能力牌、X 费牌时的随机目标与结算顺序，X 费牌（金属化、弹跳药瓶、串刺、旋风斩、诸神黄昏等）按自动打出规则结算（X=当前能量，有化学物X 时再加 2）且不扣能量，能力牌在丢弃后是否播放原版能力牌打出动画并从战斗中移除（弃牌堆里没有、之后抽不到），丢弃时死亡律动与时间扭曲确实不计数，非能力牌带 消耗 时移入消耗堆并触发遗物/能力 onExhaust、盛怒计数，敌人全灭后再丢弃指向牌不报错；切割选中的牌回到手牌（而不是消失）、附加的 虚无 在卡面是否高亮、回合结束是否被消耗；三张稀有度牌在卡池、商店与图鉴中的显示。

## 第十一批：玻璃刀刃改为小刀命中即获得格挡（2026-10-31）

### 玻璃刀刃：被格挡的小刀命中也触发

- **现象**：玻璃刀刃的 debuff 文案写的是「每当你用 小刀 攻击该敌人时」，但实现只在小刀造成实际生命伤害后才给格挡；小刀被格挡、被无实体/坚不可摧减伤或目标生命未变时不会获得格挡。
- **修复**：`ShivDamageAction` 和 `ShivDamageAllAction` 在动作开始时记录目标是否可被命中，动作结算后按敌人身上的 `GlassKnifeMarkPower` 补发 `GainBlockAction`，不再比较前后生命值。小刀命中但未掉血（格挡、无实体、心脏坚不可摧等）也获得格挡；目标在命中前已死亡/逃离的取消攻击不触发。仍沿用原版 `BlockReturnPower`（以手拒之）的图标，但原版能力对所有攻击触发，无法限制为小刀，因此保留轻量标记 `GlassKnifeMarkPower`，由小刀伤害动作负责触发；触发时按原版做法先调用 `mark.flash()` 让能力图标闪烁，再用 `Settings.FAST_MODE` 补格挡。
- **文案**：卡牌与 debuff 统一为「每当你使用 小刀 攻击该敌人时，获得 X 点格挡。」；卡牌沿用 `*小刀`（金色关键词），能力文案沿用原版能力字符串的 `#y小刀` / `#y格挡` 写法，衍生牌小刀仍走原版 `Shiv` 本地化。
- **验证**：`mvn -B clean package`（JDK 8）与 `scripts/verify.ps1 -CheckJar` 通过；仍需游戏内验收小刀被格挡/无实体/心脏坚不可摧时是否给格挡，以及单体与死吧死吧死吧群攻两条路径。

## 第十批：小刀卡面文案与「死吧死吧死吧」同时结算（2026-10-31）

### 小刀卡面文案跟随两个能力

- **现象**：乾坤一掷（`Unload`）让小刀获得保留、死吧死吧死吧（`Die Die Die`）让小刀攻击所有敌人，但小刀卡面始终是原版「造成 n 点伤害。 NL 消耗 。」，玩家看不出这两个能力已经生效。
- **实现**：新增 `patches.ShivDescriptionPatch`，给 `AbstractCard.initializeDescription` 加前缀：小刀实例的文案改从本模组 `anotherspirerework:Shiv` 条目取——
  - 仅乾坤一掷：`保留 。 NL 造成 !D! 点伤害。 NL 消耗 。`
  - 仅死吧死吧死吧：`对所有敌人造成 !D! 点伤害。 NL 消耗 。`
  - 两者兼有：`保留 。 NL 对所有敌人造成 !D! 点伤害。 NL 消耗 。`
  伤害数字仍由 `!D!` 在渲染时取值；没有能力时读取原版 `Shiv` 字符串并按原版文案恢复，不覆盖原版本地化。两个能力的 `onInitialApplication` / `onRemove` 都会刷新手牌、抽牌堆、弃牌堆与消耗堆里的所有小刀（新生成的小刀在构造时就会带正确文案）。`onRemove` 在移除动作把能力移出列表之前触发，因此两个能力各带一个 `isActive()` 标记，移除时不再写自己的那一行。
- **验证**：`PatchContractTest` 增加文案变体映射断言（无/保留/全体/两者 → `-1/0/1/2`）。

### 死吧死吧死吧：所有敌人同时结算

- **之前**：`ShivPatch` 对每个敌人各排一个 `ShivDamageAction`，小刀依次命中，动画与结算都是一个敌人接一个敌人。
- **现在**：新增 `actions.ShivDamageAllAction`（继承原版 `DamageAllEnemiesAction`），一次 action 对全部敌人同时结算，类似顺劈斩；攻击特效仍传 `AttackEffect.SLASH_HORIZONTAL`（小刀自己的攻击特效），不换成顺劈斩的 `CleaveEffect`。涂毒仍按敌人逐个排 `ApplyPowerAction`（原版 `ApplyPowerAction` 会跳过已死亡的敌人）；玻璃刀刃的格挡奖励改为在该 action 结算完成后，按「实际掉血」的敌人逐个补发，语义与单体 `ShivDamageAction` 一致。
- **验证**：`PatchContractTest` 断言 `ShivDamageAllAction` 继承 `DamageAllEnemiesAction`、`update` 调用 `rewardGlassKnife`、`rewardGlassKnife` 调用 `getPower` 与 `GainBlockAction`，以及 `ShivPatch.allEnemies` 使用新 action 与 `PoisonPower`。

验证：`mvn -B clean package`（JDK 8）通过（255 个源文件，127 个补丁目标，`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。
仍需游戏内验收：持有乾坤一掷/死吧死吧死吧/两者时，手牌、抽牌堆、弃牌堆、消耗堆里的小刀文案；打出死吧死吧死吧后新生成的小刀；多敌人战斗里小刀同时命中全部敌人、只播一次小刀特效；玻璃刀刃与涂毒在这套同时结算下的表现；能力被移除后文案恢复。

## 第九批：重启 + 羽化：选中的牌被随后洗回抽牌堆（2026-10-31）

### 重启 + 羽化：先弹选牌、后洗手牌

- **现象**：持有「羽化」时打出「重启」，羽化的选牌界面先弹出；选中的牌加入手牌后，「重启」才把手牌洗入抽牌堆，于是选牌没有任何实际效果。弃牌堆为空时必现（例如第一回合手牌里就有重启）。
- **原因**：`ShuffleAllAction`（重启）只负责弃牌堆：它在第一次 `update` 里把「手牌 → 抽牌堆」的 `PutOnDeckAction` 用 `addToTop` 排进队列，重启随后再排一个 `ShuffleAction`。旧实现只要 `ShuffleAllAction.isDone` 就置 `pendingShuffle`，而它结束的那一帧 `PutOnDeckAction` 还没轮到；弃牌堆为空时没有洗牌动画（`SoulGroup`）可等，`receivePostDungeonUpdate` 里的 `tick()` 当帧就 `fire()`，选牌动作于是插到了 `PutOnDeckAction` 前面。结果「选牌 → 加入手牌」先结算，紧接着 `PutOnDeckAction` 把整只手牌（含刚选中的牌）搬回抽牌堆。弃牌堆非空时只是被洗牌动画挡住，所以此前没暴露。
- **修复**：`ShuffleTriggerPatch` 把重启的洗牌拆成三步：`ShuffleAllAction` 结束只置 `waitingForHandOnDeck`；`PutOnDeckAction` 结算后再置 `waitingForFinalShuffle`；重启的 `ShuffleAction` 结算后才置 `pendingShuffle`。`flush()` 在这两个标记清空前一律不触发。若某条流程没有补 `ShuffleAction`，紧随其后的 `DrawCardAction` 会把它当作已完成（此时排在它前面的动作都已结算）。
- **验证**：`PatchContractTest` 新增 `rebootShuffleOrderRegression`——`All.after` 只能写 `waitingForHandOnDeck`、不能直接写 `pendingShuffle`；`HandOnDeck` / `FinalShuffle` 分别挂在 `PutOnDeckAction.update` / `ShuffleAction.update` 上并写各自标记；`flush` 必须同时读这两个标记。

验证：`mvn -B clean package`（JDK 8）通过（253 个源文件，126 个补丁目标，`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。
仍需游戏内验收：第一回合（弃牌堆为空）持有羽化打重启，选牌应出现在手牌已洗入抽牌堆之后、且选中的牌留在手里；弃牌堆非空时行为不变；羽化叠加到 2 层时同样只弹一次界面。

## 第八批：小屋子取消选牌恢复「回忆」、星盘放开 HEALING、小屋子文案补注（2026-10-31）

### 小屋子：取消选牌后「回忆」仍置灰

- **现象**：在休息处点「锻造」（抽烟/净化的选牌界面同理）后点取消，营火回来了，但「回忆」按钮仍是灰的、点不了。
- **原因**：`TinyHouse.arm` 在点任意其它选项时把「回忆」置灰；取消时 `CampfireUI.reopen` 的后缀只退还了刚点的选项（`lastUsed`），没有把「回忆」还回去，于是它一直保持 `usable = false`。
- **修复**：新增 `recallLockedByArm`，记录「这一次点击是否由本选项锁掉了回忆」。`CancelledChoice` 退还选项时只在本次锁掉的情况下恢复「回忆」；此前已经真正用掉其它选项而锁住的「回忆」不会被取消解锁。`arm`/`tick`/`reset` 同步清理该标记。
- **验证**：`PatchContractTest` 新增「取消后退还选项与回忆」的断言（`CancelledChoice.after` 至少两次 `usable` 写入）。

### 星盘：允许出现 HEALING 卡

- **之前**：`ChooseDeckCardsEffect.isPickable` 排除带 `AbstractCard.CardTags.HEALING` 的牌，40 张候选里永远没有狂宴、死亡收割、自我修复、许愿、包扎、噬咬等 HEALING 牌。
- **现在**：不再按该标签过滤。星盘是把选中的牌**加入牌组**、不在战斗内生成；原版 `CardLibrary.getAnyColorCard` 本身不过滤 HEALING，过滤只来自本模组。基础/特殊稀有度、状态与诅咒仍排除。
- **验证**：`PatchContractTest` 反向断言 `isPickable` 不再调用 `contains`；`verify.ps1` 断言该源码不再出现 `CardTags.HEALING`。

### 本地化

- 小屋子：`你可以在休息处选择任意数量的选项。（不包括回忆）` / `You may choose any number of options at Rest Sites. (Recall excluded)`；中英 key/字段不变，`DESCRIPTIONS[1]` 仍为 flavor。
- README 中英两张遗物表同步（小屋子补「不包括回忆」，星盘去掉 HEALING 排除）；`verify.ps1` 增加「小屋子描述必须提到回忆」的双语断言。

验证：`mvn -B clean package`（JDK 8）通过（253 个源文件，124 个补丁目标，`PatchContractTest`、`SaturatingMathTest` 全部通过）；`verify.ps1 -CheckJar` 通过。
仍需游戏内验收：真实营火里「锻造→取消」后回忆可点、此前已用过选项的营火里回忆仍灰；星盘 40 张候选里确实能刷出 HEALING 牌并正常加入牌组。

## 第七批：遗物改为「一件遗物一个类」（2026-10-30）

遗物实现从「包装类 + 分散在原版类上的补丁」改为与卡牌一致的范式：每件被重写的遗物在
`src/main/java/anotherspirerework/relics/<名称>.java` 里一个类，继承原版遗物类，只覆写改动的钩子；
`patches/RelicSwapPatch` 在 `RelicLibrary.initialize()` 之后把原版原型替换为这些类（保留原版 ID、图片、
品级与全部获取路径）。共 **45** 个遗物类：40 件行为重写（含送货员的隐藏补货）、化学物 X 与李家华夫饼的
生成条件、瓶装三遗物的幕数门槛。

- 删除旧实现：`patches/RelicReworkPatch`、`NewRelicFixes`、`RareRelicFixes`、`ReportedRelicFixes`、
  `TurnRelicFixes`、`StrangeSpoonExhaust`、`TinyHouseCampfirePatch` 与 `relics/ReworkedRelic`。
- 跨遗物的规则保留为独立补丁：`RelicSwapPatch`（替换表）、`ActFourRelicBlockPatch`（27 件不进第四幕）、
  `RelicTierPatch`（旧存档遗物池修复）、`ShopRelicPatch`（遗物池抽取与条件遗物保留）、`ShopPricePatch`。
- 原版写在别处（`hasRelic` 判断、伤害管线、奖励界面、洗牌事件）的行为放进对应遗物类的嵌套补丁；
  存档字段类改为 `relics.BlackStar.SaveData`、`relics.PrismaticShard.StatMigration`、
  `relics.StrangeSpoon.SaveData`、`relics.SneckoEye.Migration`（字段键不变，旧存档可继续读）。
- 顺手修正：`scripts/verify.ps1 -CheckJar` 与文档里的产物名改为实际的 `target/anotherspire.jar`。

验证：`mvn -B clean package`（JDK 8）通过（SaturatingMathTest、PatchContractTest 124 个补丁目标），
`verify.ps1 -CheckJar` 通过。仍需游戏内验收：读档后的遗物文案/品级/池、N'loth 事件的直接构造、
小屋子营火流程、勺子的跨存档恢复。

## 第六批：新增串刺/转化（2026-10-24）

| 卡牌 | 原版 ID | 改动 | 实现 |
|---|---|---|---|
| 串刺 | `Skewer` | X 费，造成 9（12）点伤害 X 次 | 复用原版 `SkewerAction`；升级只 `upgradeDamage(3)` |
| 转化 | `Transmutation` | 1（0）费，消耗所有手牌；每消耗一张牌，将一张随机牌加入手牌 | 新增 `ExhaustAllHandAction` 报告实际消耗张数；随机牌沿用枯木树枝的 `AbstractDungeon.returnTrulyRandomCardInCombat()` + `MakeTempCardInHandAction`，手牌满时按原版规则进入弃牌堆 |

两者都是原版卡「串刺」「转化」的替换（需求中的「新增」指新增条目），沿用原版 ID 与图片路径。替换表 128 → **130**。

验证：`mvn -B clean package`（JDK 8）编译 210 个源文件，202 个补丁目标与全部契约测试通过；`verify.ps1 -CheckJar` 通过。
仍需游戏内验收：串刺的 X 次数与化学物 X 加成、转化在满手牌时的替换与弃牌堆溢出、以及枯木树枝同时持有时的双倍印牌。

## 第五批反馈修复（2026-10-17）

| 项 | 之前 | 现在 | 实现 |
|---|---|---|---|
| 立地升天 | 击杀判定照搬狂宴（爪牙、半死不算），文本「斩杀」 | 照搬原版**分离**：目标 `isDying` 或生命 ≤ 0 即进入神格；文本同分离「如果这张牌杀死了敌人」 | `ReachHeavenAction` 改为 `SunderAction` 的写法（`ACTION_DUR_FASTER`、`addToBot`） |
| 羽化 | 叠加后仍按原版 `SeekAction` 必须选满 n 张，描述不显示数量 | 最多选 n 张；buff 描述与选牌界面提示都显示 n | 新增 `ShuffleSeekAction`：`gridSelectScreen.open(group, n, true, msg)`（原版"任意张数"模式），提示语放在羽化的 `EXTENDED_DESCRIPTION`；手牌上限改用 `BaseMod.MAX_HAND_SIZE` |
| 涅槃 | 计数器只从能力生效后开始数，打出第二张时数值不统一 | 计数器 = 原版 `cardsPlayedThisTurn`（含涅槃本身与之前打出的牌），多张共用；在 `onAfterUseCard` 判定，第 5 张打出的是涅槃时按叠加后层数立即结算；已结算后再叠加的涅槃在 `stackPower` 里补上自己的 2 张 | `NirvanaCounterPower` |
| 壶铃 | 举重按钮仍显示原版「（最多+3）」 | 「在战斗开始时获得+1力量和+1敏捷。（最多+5）」 | `NewRelicFixes$GiryaLiftText`（`LiftOption` 构造器后缀）；新增 `localization/{eng,zhs}/UIStrings.json` 并由主类加载，`verify.ps1` 的双语检查纳入 UIStrings |
| 如水 | buff 显示叠加层数 | 不显示计数器（`amount = -1`，`stackPower` 不改变它） | `LikeWaterCalmPower` |
| 结茧 | buff 描述固定为一个 [E] | 描述显示叠加后的能量数（同原版能量提升的写法） | `ShuffleEnergyPower.updateDescription` |

羽化体验优化：洗牌事件现在把被打断的抽牌还要抽的张数（按手牌上限截断）传给监听者（`ShuffleTriggerPatch.drawsAfterShuffle()`）；
抽牌堆张数不超过这个数时，接下来的抽牌本来就会把整个抽牌堆抽进手牌，`ShuffleSeekPower` 不再弹出选牌界面。

### 小屋子闪光

- **保留正常拾取闪光**：原版 `instantObtain()` 给每件遗物的那一次闪光原样保留。
- **删除额外闪光**：`TinyHouseEquip` 不再自己 `flash()`，拾取时只闪一次。
- **闪光时机改到休息处**：新增 `TinyHouseCampfirePatch$RestRoomPulse`（`AbstractRelic.onEnterRoom` 后缀），进入 `RestRoom` 时 `beginLongPulse()` + `flash()`，与送货员/会员卡在商店里一样持续脉冲；进入其它房间（含离开休息处）时 `stopPulse()`。存档并在休息处读档时同样会重新点亮。
- **回忆与其它选项互斥**：`TinyHouseCampfirePatch.arm` 认出 `RecallOption`——选「回忆」时不调用 `reopen`，营火与选项按原版消失；先用了其它选项，则把「回忆」置灰（`usable = false`）。
- **删除旧奖励界面代码**：原 `effects/TinyHouseEffect`（拾取时升级 1 张牌并打开 3 组无色卡奖励的 `combatRewardScreen.open`）已删除；`TinyHouseEquip` 前缀继续拦截原版 `TinyHouse.onEquip` 的金币/药水/无色牌奖励，只保留本模组的自由营火。

验证：`mvn -B clean package`（JDK 8）202 个补丁目标与全部契约测试通过；`verify.ps1 -CheckJar` 通过。

## 第五批：供奉/天眼/欺瞒现实/堆栈调整，替换审判/立地升天/摆手/暴力，修复义愤填膺结算顺序（2026-10-17）

> 此前同日的两轮实现（含小屋子拾取不闪光、星系仪弹窗等待两项附带修复）未符合需求，已整体撤回后按需求重做。

### 卡牌

| 卡牌 | 原版 ID | 改动 | 实现 |
|---|---|---|---|
| 供奉 | `Consecrate` | 1（0）费，每命中一名敌人抽 1 张 | 升级只 `upgradeBaseCost(0)` |
| 天眼 | `ThirdEye` | 2（3）张洞见放入抽牌堆 | 同怒火中烧，`MakeTempCardInDrawPileAction(…, true, true)` |
| 欺瞒现实 | `DeceiveReality` | 洞见与奇迹放入抽牌堆 | 同上 |
| 堆栈 | `Stack` | 1（0）费，格挡 = 抽牌堆张数（取消升级 +3）；洗牌时把这张牌放到抽牌堆顶部 | `Stack.moveToTopOfDrawPile()`，由 `ShuffleTriggerPatch.fire()` 在洗牌动画结束、剩余抽牌之前调用 |
| 审判 | `Judgement` | 3 费；目标无人工制品且生命值低于最大生命值的 20%（25%）时生命值变为 0 | `PercentJudgementAction`：原版 `JudgementAction` 的百分比版本，仍用 `InstantKillAction` 与原版特效 |
| 立地升天 | `ReachHeaven` | 3 费，15（20）伤害，斩杀时进入神格；不再加入以暴易暴 | `ReachHeavenAction`：原版 `FeedAction` 的斩杀判定（不含爪牙与半死状态） |
| 摆手 | `WaveOfTheHand` | 1（0）费，本回合每次切换姿态给予所有敌人 2 层虚弱；消耗 | `WaveOfTheHandStancePower` 继承原版 `WaveOfTheHandPower`（沿用其 ID、图标与回合结束移除），只把触发从获得格挡改为切换姿态 |
| 暴力 | `Violence` | 3 费，随机打出抽牌堆中 3（4）张攻击牌，不再消耗 | `PlayRandomAttackFromDrawPileAction`：原版 `PlayTopCardAction`（破灭/乱战）的随机攻击牌版本；抽牌堆没有攻击牌时不洗牌 |

摆手是原版卡「摆手」的替换（需求中的「新增」指新增条目），因此沿用原版 ID，不使用命名空间 ID。替换表 124 → **128**。

### 机制：义愤填膺 + 心灵堡垒 + 死亡律动

原版 `IndignationAction` 用 `addToBot` 排队姿态变化，排在该牌自己的 `UseCardAction` 之后；`UseCardAction` 触发死亡律动的伤害，
于是心灵堡垒的格挡比伤害晚。暴怒直接在 `use()` 里排队姿态变化，没有这个问题。`patches/IndignationStancePatch`（Instrument）
只把 `IndignationAction.update` 里的 `ChangeStanceAction` 改为 `addToTop`，结算顺序与暴怒一致；不改心灵堡垒本身。

### 验证

- `mvn -B clean package`（JDK 8）：**200 个补丁目标**、`PatchContractTest` 全部通过（新增 `fifthRoundRegression`）。
- `scripts/verify.ps1 -CheckJar`：双语键/词元、**128 张唯一替换**、卡图与 JAR 条目通过。
- 仍需游戏内验收：义愤填膺 + 心灵堡垒对腐化之心；堆栈在洗牌后（含羽化/套娃同时触发）位于抽牌堆顶；暴力连续打出 3（4）张及目标随机；
  立地升天击杀爪牙/觉醒者第一形态时不进神格；审判对有人工制品的敌人无效。

## 第四批：残影/诸神之黄昏/残虐天性调整、小屋子重做、皇家枕头回调（2026-10-17）

### 卡牌

| 卡牌 | 之前 | 现在 | 依据 |
|---|---|---|---|
| 残影（`Blur`） | 0 费，格挡 1（2） | **1（0）费**，格挡固定 **1** | 需求第 29 条（猎手）`（修改）` |
| 诸神之黄昏（`Ragnarok`） | 所有命中一次性入队，无逐击间隔 | 每击前 `WaitAction(0.1F)`（`FAST_MODE` 跳过） | 需求第 27 条（观者）“减缓动画速度，和原版一致” |
| 残虐天性（`Sadistic Nature`） | power 的 `amount = 1`，buff 图标显示“1” | `amount = -1`，图标不显示计数器 | 需求第 16 条（无色）“相关 buff 不显示计数器” |

实现要点：

- **残影**：`cards/green/Blur` 新增 `BASE_COST = 1`、`UPGRADED_COST = 0`、`BLOCK_PER_DRAW = 1`；
  升级只调 `upgradeBaseCost(0)`，不再 `upgradeMagicNumber`，文本仍是 `!M!`（恒为 1），无需 `UPGRADE_DESCRIPTION`。
- **诸神之黄昏**：`actions/RagnarokXAction` 新增 `HIT_PAUSE = 0.1F`，在每次
  `AttackDamageRandomEnemyAction(LIGHTNING)` 之前排队 `WaitAction`——与原版 `actions.defect.NewThunderStrikeAction`
  对随机闪电的节奏写法一致；伤害与命中数（X×2 / X×2 次）不变。
- **残虐天性**：`powers/SadisticNaturePower` 新增 `ICON_AMOUNT = -1`，构造器与 `stackPower` 都用它；
  原版 `AbstractPower.renderAmount` 只在 `amount > 0`（或允许负数）时画数字，因此图标保留、计数器消失。
  翻倍仍由 `patches/SadisticNaturePatch` 在 `WeakPower`/`VulnerablePower` 上完成，叠加纸鹤/纸蛙不受影响。

### 遗物：小屋子重做、皇家枕头回调

- **小屋子**（商店遗物）**重做**：删除“拾起时升级 1 张牌 + 3 组无色牌奖励”的 `effects/TinyHouseEffect`；
  新效果为**在休息处可以选择任意数量的选项**。
  实现见新增的 `patches/TinyHouseCampfirePatch`：不复制任何营火结算，只用
  `AbstractCampfireOption.update` / `CampfireUI.updateTouchscreen` 捕捉“这一帧用掉了哪个选项”，把它置灰，
  等该选项的特效与界面结束后（主类 `receivePostDungeonUpdate` 里的 `tick()`）用 `CampfireUI.reopen()`
  把营火放回去，并把房间标记为完成，地图/继续按钮照常是离开营火的路。
  `RareRelicFixes$TinyHouseEquip` 只保留拾取闪光；品级（商店）与旧存档搬池逻辑不变。
  在选牌界面点取消会退还该选项（取消时原版自己调 `reopen()`，据此判断）。
- **皇家枕头** **回调**：删除 `patches/RegalPillowPatch`（自由休息、接管回血、捕梦网、描述覆盖）与
  中英 `RelicStrings` 的 `anotherspirerework:Regal Pillow` 条目；回到原版“休息额外回复 15 点生命”，
  仍按需求第 23 条不进第四幕。

### 本地化

- `Tiny House`：`你可以在休息处选择任意数量的选项。` / `You may choose any number of options at Rest Sites.`
  （`DESCRIPTIONS[1]` 保留“小小的屋子！”作为 flavor）。
- 删除 `Regal Pillow` 条目（双语同步），`verify.ps1` 新增“该键必须不存在、小屋子必须提到休息处”的断言。
- 残影、诸神之黄昏、残虐天性的文本无需改动（数值/节奏/图标表现变化，词元不变）。

### 验证

- `scripts/verify.ps1`：双语键/词元、124 张唯一替换、小屋子与皇家枕头的新断言。
- `mvn -B clean package`（JDK 8）：**199 个补丁目标**、全部契约测试通过（新增 `fourthRoundRegression`）。
- 仍需游戏内验收：残影 1（0）费与回合内抽牌结算、诸神之黄昏在 X=1/2/3 与化学物 X 下的逐击节奏、
  残虐天性图标无数字且与纸鹤/纸蛙叠加、小屋子的营火（休息/锻造/抽烟/举重/挖掘各一次、界面关闭后才放回营火、
  最后能正常离开）、皇家枕头回到原版行为。

## 第三批：7 张新卡、3 项遗物改动与商店降价（2026-10-16）

### 卡牌

- **新增 7 张**（沿用原版 ID 与原版图片路径，进入 `CardSwapPatch` 替换表，总数 117 → **124**）：
  - 静默猎手：猎杀者（`Predator`，稀有度改普通，2 费，15（18）点伤害 + 下回合多抽 2（3）张）、
    突然一拳（`Sucker Punch`，1 费，7（10）点伤害 + 2 层虚弱，升级只加伤害）、
    残影（`Blur`，0 费，本回合内每抽 1 张牌获得 1（2）点格挡）、
    弹跳药瓶（`Bouncing Flask`，X 费，随机给予敌人 6 层中毒 X（X+1）次）
  - 观者：疾风连击（`FlurryOfBlows`，0 费，4（6）点伤害；转换姿态时从弃牌堆/抽牌堆/消耗堆回到手牌）、
    诸神之黄昏（`Ragnarok`，X 费，随机对敌人造成 X×2 点伤害 X×2 次，消耗；升级取消消耗）
  - 无色：残虐天性（`Sadistic Nature`，2（1）费能力牌，敌人身上的虚弱与易伤效果翻倍，可与纸鹤/纸蛙叠加）
- **修改 3 张**：灾祸（`Bane`，稀有度普通 → 罕见，伤害 7（10）→ **8（10）**）、
  飞膝（`Flying Knee`，伤害 10（12）→ **8（11）**）、
  催化剂（`Catalyst`，升级奖励由“中毒三倍”改为**保留**，仍是 1 费翻倍 + 消耗）

### 校对：本轮核对代码与需求/文档时发现并修正的偏差

| 项 | 之前 | 现在 | 依据 |
|---|---|---|---|
| 致命毒药 | 中毒 6（9） | 中毒 **7（9）** | 需求第 23 条与第二批记录都是 7（9），代码少 1 |
| 飞膝 | 伤害 10（12） | 伤害 **8（11）** | 需求第 25 条与第二批记录 |
| 灾祸 | 伤害 7（10）、普通 | 伤害 **8（10）**、**罕见** | 需求第 24 条 |
| 交锋（README 行） | 14（18） | 10（14） | 代码与需求一致，README 过期 |
| 活动肌肉（README 行） | 0 费、4（8） | 1（0）费、5 | 同上 |
| 断魂斩（README 行） | 16 | 10 | 同上 |
| 旋风斩（README 行） | 6（10） | 6（7） | 同上 |
| 灼热攻击（README 行） | 10（13） | 7（10） | 同上 |
| 玻璃刀刃（README 行） | 8 点伤害 | 4（6）点伤害 | 同上 |
| 扫荡射线（README 行） | 6（7）伤、抽 2（3） | 10（14）伤、抽 1（2）、加黏液 | 同上 |
| 精简改良（README 行） | 18（22） | 22（28） | 同上 |
| 快斩（README 行） | 8 点伤害 | 10（14）点伤害 | 与代码一致；需求写 8，按“仅数值差异以模组为准”保留实现 |

其余 124 张的数值已逐张对着 `baseDamage/baseBlock/baseMagicNumber` 与升级增量核对过，与需求一致。

### 遗物与机制

- **皇家枕头**：休息成为自由行动。休息照常结算（最大生命 30% + 15、`onRest`、捕梦网奖励），
  但营火不结束，休息后仍可选升级/抽烟/举重/挖掘；房间标记为完成，地图按钮照常是离开营火的路。
- **瓶装旋风 / 瓶装闪电 / 瓶装火焰**：原效果不变，仅第三幕起才可能从遗物池抽出；
  第一、二幕抽到它们时不消耗池位（留在可存档的池里），其余 `canSpawn` 条件仍按原版处理。
- **商店遗物降价**：罕见遗物基准价 −50、稀有遗物 −100（250 / 300 → 200 / 200）。

### 反馈修复（本轮）

1. **皇家枕头休息不回血**：自由休息原来把回血排进了 Action 队列（`HealAction`），但
   `GameActionManager.addToBottom` 只在房间处于 `RoomPhase.COMBAT` 时才会入队，营火房间下动作被**静默丢弃**，
   于是休息只闪了一下遗物、生命没变。现在改为直接 `AbstractPlayer.heal(30% + 15, false)`，
   与 `CampfireSleepEffect` 的写法一致；契约测试新增断言：`before` 必须调用 `heal`、且不得再构造 `HealAction`。

### 落点（新增文件）

| 文件 | 作用 |
|---|---|
| `cards/green/Predator`、`SuckerPunch`、`Blur`、`BouncingFlask` | 第三批的猎手牌 |
| `cards/purple/FlurryOfBlows`、`Ragnarok` | 第三批的观者牌 |
| `cards/colorless/SadisticNature` | 第三批的无色牌 |
| `powers/BlurDrawPower` | 残影：本回合抽牌给格挡，回合结束自我移除 |
| `powers/SadisticNaturePower` | 残虐天性的开关与文本 |
| `actions/BouncingFlaskXAction` | 弹跳药瓶的 X 次结算（交给原版 `BouncingFlaskAction`） |
| `actions/RagnarokXAction` | 诸神之黄昏的 X×2 次随机打击（交给原版 `AttackDamageRandomEnemyAction`） |
| `actions/ReturnCardToHandAction` | 从抽牌堆/消耗堆回到手牌（原版只有弃牌堆版本） |
| `patches/FlurryOfBlowsPatch` | 姿态变化时把疾风连击从抽牌堆/消耗堆取回 |
| `patches/SadisticNaturePatch` | 虚弱/易伤的伤害钩子翻倍 |
| `patches/RegalPillowPatch` | 皇家枕头的自由休息、描述与捕梦网（**第四批已删除**，机制改由小屋子承担） |
| `patches/ShopPricePatch` | 商店遗物折价 |

### 需要你提供的卡图

这 7 张都沿用原版类型（攻击/技能/能力不变），原画不会露框，**不需要新卡图**。
想换的话按本文件末尾的「卡图」放图即可。

### 验证

- `mvn -B clean package`（JDK 8）：199 个补丁目标、全部契约测试通过（新增 `thirdRoundRegression`）。
- `scripts/verify.ps1 -CheckJar`：双语键/词元、124 张唯一替换、卡图与 JAR 条目全部通过。
- 仍需游戏内验收：残影的抽牌结算时机、弹跳药瓶与诸神之黄昏的 X 费（含化学物 X）、
  疾风连击从消耗堆回手、残虐天性与纸鹤/纸蛙/其它模组伤害修正的叠加、皇家枕头的营火流程、
  瓶装三遗物的幕数门槛。

## 第二批：新增 21 张卡与 12 件遗物（2026-10-11）

### 卡牌

- **新增 21 张**（沿用原版 ID 与原版图片路径，进入 `CardSwapPatch` 替换表，总数 96 → **117**）：
  - 铁甲战士：恶魔形态（`DemonForm`，能力牌，3 费，虚无；消耗堆每有一张牌，对敌伤害 +1，升级去掉虚无）
  - 静默猎手：致命毒药（`Deadly Poison`，中毒 7（9），消耗）、灾祸（`Bane`，伤害 8（10）；目标中毒时把未被格挡的伤害转为等量中毒）、飞膝（`Flying Knee`，伤害 8（11）；目标虚弱时伤害翻倍）、催化剂（`Catalyst`，原效果不变，稀有度改普通）
  - 故障机器人：暴风雨（`Tempest`，X 费，生成 X（X+1）个闪电，**不消耗**）、超频（`Steam Power`，原效果不变，稀有度改普通）
  - 观者：流云飞袖（`FlyingSleeves`，保留，2 点伤害 4（5）次）、腰带抽打（`SashWhip`，0 费，4（5）点伤害，平静时给予 1（2）层虚弱）、评估（`Evaluate`，8（11）点格挡，加一张洞见进抽牌堆）、涅槃（`Nirvana`，能力牌，回合内打出第 5 张牌时下回合抽 2 张，升级获得固有）、精神护盾（`SpiritShield`，技能→能力牌，2（1）费，平静时受攻击伤害减半，按层数 1/2ⁿ 叠加）、化体为空（`EmptyBody`，技能→能力牌，罕见，回合结束时退出姿态并获得 7（9）点格挡）、化智为空（`EmptyMind`，原效果不变，稀有度改普通）
  - 无色：花样百出（`Jack Of All Trades`，技能→能力牌，2（1）费，每花费 4 点能量获得 1 点）、亮剑（`Flash of Steel`，5（8）点伤害并抽 1 张）、妙计（`Finesse`，3（5）点格挡并抽 1 张）、迅捷打击（`Swift Strike`，7（10）点伤害，随机攻击牌入手并带虚无+消耗）、优秀直觉（`Good Instincts`，6（9）点格挡，随机技能牌入手并带虚无+消耗）、心灵震慑（`Mind Blast`，1（0）费，固有，伤害等于牌组张数）、闪亮登场（`Dramatic Entrance`，固有，10（12）点全体伤害，消耗）
- **修改 9 张**：活动肌肉（1（0）费，5 点临时力量）、弹回（复制保留黑暗充能球数值）、扫荡射线（升级 +4 伤害，弃牌堆加黏液）、蒸汽护壁（抽牌堆加晕眩）、飞跃（改罕见）、狂乱撕扯（2（1）费，消耗全部状态牌，每张随机 7 点伤害）、多重释放（激发**所有**充能球 X（X*2）次）、雷霆打击（消耗 1 费 3 点 → 3 费消耗、升级去消耗）、精简改良（18（22）点伤害）。

### 遗物

- **品级变化**：棱镜碎片 → BOSS 遗物；小屋子 → 商店遗物（不额外限制生成层数）。品级在遗物构造器里改写，遗物池、宝箱与图鉴都跟着走；**旧存档的遗物池**需要单独修复，见下面的「修复：旧存档的遗物池没有跟着品级变化走」一节。
- **勇气投石索**：1 点力量 + 1 点敏捷（中英文本地化同步，含 `ReworkedRelic` 与原生实例两条路径）。
- **星系仪**：修掉 `#b`（`、#b10` 改为 `、 #b10`）并同步英文描述。
- **机械臂**：恢复每 2 回合计数，并且额外生成一个**随机充能球**（`Inserter` 的 `onEquip` 把计数归零）。
- **新增 12 件**（全部通过补丁改造原版遗物，不注册新遗物）：
  - 星盘（40 张任意颜色牌任选，排除基础/特殊稀有度、状态、诅咒与 HEALING）
  - 小屋子（先升级 1 张牌，再给 3 组无色牌奖励，奖励界面沿用原版“小屋子”标题）
  - 紫色莲花（离开平静额外抽 1 张）
  - 牧师的脸（每场战斗后 +2 最大生命）
  - 异蛇之眼（每回合多抽 **3** 张；存档迁移 `SneckoHandV1` 为旧存档补上第 3 个手牌位）
  - 扭曲漏斗（中毒多触发 2 次；血条绿色长度按 7+6+5 预览）
  - 美琅脂（打出无色牌获得 3 点格挡；原版洗牌预见被替换）
  - 生物样本（中毒伤害扩散给其他敌人；原版死亡转移被替换）
  - 转经轮（精英与 BOSS 额外多一组卡牌奖励，BOSS 因此是 2 组稀有）
  - 黄金眼（每回合开始预见 3；不再给其他预见 +2）
  - 针线（每回合开始获得 2 点多层护甲）
  - 恩洛斯的礼物（精英额外掉落一组稀有牌；不再提高稀有牌出现率）

### 需求澄清（本轮确认）

| 项 | 采用 |
|---|---|
| 扭曲漏斗 | 额外触发 **2** 次，例：7 层 → 失去 7+6+5，剩 4 层；血条同步预览 |
| 涅槃 | 回合内打出**第 5 张**牌时触发 |
| 致命毒药 | 中毒 7（**9**） |
| 化体为空 | 格挡 7（**9**） |
| 星盘 | **不出现**基础牌（也不出现特殊/状态/诅咒/HEALING） |
| 美琅脂 | 状态牌与诅咒牌不算无色牌 |

### 反馈修复（本轮）

1. **黄金眼**：第一回合原来是“先抽牌、后预见”，因为基础游戏把起手抽牌排在回合开始遗物之前。现在改为在**抽牌之前**先预见（`applyStartOfCombatPreDrawLogic` 的钩子），紧接着的回合开始跳过一次，第一回合不会预见两次；第二回合起维持原样。抽牌堆为空时仍先洗牌再预见。
2. **恩洛斯的礼物**：精英掉落的额外稀有牌奖励现在把奖励的 boss 标记置为 true，图标与 BOSS 的稀有牌奖励一致（金色）。该标记只影响图标，不影响抽卡逻辑；转经轮额外给的那组是普通牌，保持普通图标。
3. **蒸汽护壁**：去掉“消耗”（`requirements.txt` 第 68 行已同步删除）。中英文描述都删掉“消耗 / Exhaust”，`UPGRADE_DESCRIPTION` 一并移除；`verify.ps1` 的断言由“升级版必须写消耗”改为“两种语言都不得出现消耗”。
4. **能力图标**：新增 `patches/PowerArtLoaderPatch`，见下一节。

### 需要你提供的卡图（改了类型，原画会露框）

只有把 500×380（或 250×190）图片放进 `src/main/resources/anotherspirerework/images/` 才会替换原版卡图，
文件名用卡牌 ID 去空格或原版图片名都可以：

| 卡牌 | 新类型 | 文件名 |
|---|---|---|
| 精巧刺击 | 技能 | `masterful_stab.png` / `MasterfulStab.png` |
| 改造现实 | 技能 | `carve_reality.png` / `CarveReality.png` |
| 精神护盾 | 能力 | `spirit_shield.png` / `SpiritShield.png` |
| 化体为空 | 能力 | `empty_body.png` / `EmptyBody.png` |
| 花样百出 | 能力 | `jack_of_all_trades.png` / `JackOfAllTrades.png` |

已提供的 9 张（跃跃欲试、乾坤一掷、死吧死吧死吧、熔化、核心电涌、重编程、结茧、羽化、暴雪）保持不变。

### 能力图标（可选，同样是放图才生效）

本模组自己新增的能力目前借用原版图标。想换的话，把图标放进：

```
src/main/resources/anotherspirerework/images/powers/
    <名字>_48.png    48×48，buff 栏里的小图标
    <名字>_128.png   128×128，获得 / 触发时的放大闪光
```

- 两种尺寸**互不影响**：只给 `_48` 时放大闪光仍是原版图标，只给 `_128` 时 buff 栏仍是原版图标；两个都不给就用现在的图标。
- 游戏是用固定缩放绘制这两个图标的（1.17 倍与 3 倍），所以文件尺寸必须与后缀一致：`_48` 必须 48×48，`_128` 必须 128×128，PNG 需正方形、透明背景。
- `<名字>` 可以写能力的 ID 去掉 `anotherspirerework:` 前缀（下表第一列），也可以写类名（如 `NirvanaCounterPower`）。
- 只处理本模组自己的能力；原版能力（力量、多层护甲……）即使撞名也不会被替换。
- `scripts/verify.ps1` 会检查尺寸与命名，对不上或名字不认识会给出警告。

| 文件名前缀 | 来源卡牌 | 现在借用的图标 |
|---|---|---|
| `ShivAllEnemies` | 死吧死吧死吧 | accuracy |
| `ShivPoison` | 涂毒 | envenom |
| `ShivMastery` | 乾坤一掷 | accuracy |
| `GlassKnifeMark` | 玻璃刀刃（挂在敌人身上） | talk_to_hand |
| `BattleHymnSmite` | 战歌 | hymn |
| `LikeWaterCalm` | 如水 | like_water |
| `StudyInsight` | 研习 | draw |
| `DevotionDraw` | 虔信 | devotion |
| `Mark` | 点穴的印记（敌人身上） | pressure_points |
| `FreeSkill` | 回环踢（下一张技能牌 0 费） | swivel |
| `NextTurnFocus` | 飞跃 / 暴雪 / 超能光束 | focus |
| `HelloWorldAnyCard` | 你好，世界 | hello |
| `CreativeAIUpgraded` | 创造性AI+ | ai |
| `Scuffle` | 乱战 | mayhem |
| `Chrysalis` | 结茧 | energized_blue |
| `Metamorphosis` | 羽化 | carddraw |
| `DemonFormExhaust` | 恶魔形态 | demonForm |
| `Nirvana` | 涅槃 | nirvana |
| `SpiritShield` | 精神护盾 | mental_fortress |
| `EmptyBody` | 化体为空 | no_stance |
| `JackOfAllTrades` | 花样百出 | energized_blue |

### 已知限制（无图形环境无法验收）

- **花样百出**：每张牌各有一个独立 buff 实例（同 ID 直接写入 `player.powers` 以绕过叠加），因此“多个计数器”成立；
  读档时同 ID 的多个实例可能被合并成一个图标，计数会合并计算。
- **精神护盾**：只对 `NORMAL` 伤害生效（怪物攻击），中毒/失去生命/荆棘不受影响；叠加是 1/2ⁿ。
- **扭曲漏斗 / 生物样本**：两者都改中毒结算，同时持有时掉血次数会叠加（7+6+5 再各扩散一次），未做额外抑制。
- **转经轮 / 恩洛斯的礼物**：额外奖励用 `new RewardItem()` 生成，会正常消耗卡牌随机数。
- **黄金眼**：预见 3 的时机与“先见之明”一致（抽牌堆为空先洗牌，第一回合在起手抽牌之前）。
- **小屋子 / 星盘**：都在拾起后通过 effect 排队等待界面关闭，若拾取时已打开地图/牌组界面会等它关掉再弹。

### 修复：旧存档的遗物池没有跟着品级变化走

**现象**：继续一局在品级改动之前开的存档后，商店里**还会刷出棱镜碎片，而且标价异常高**；小屋子**永远刷不出来**。

**根因**：遗物池是**随存档保存**的字段（`SaveFile.shop_relics` / `boss_relics`），`AbstractDungeon.loadSave` 只做原样赋值，
不会按品级重建。那局存档把棱镜碎片留在 `shopRelicPool`、把小屋子留在 `bossRelicPool`：前者实例已经是 BOSS 品级，
而 `AbstractRelic.getPrice()` 对 BOSS 返回 **999** 金币，于是商店里偶发一件天价遗物；后者根本不在商店池里，
所以商店永远刷不出小屋子。新开局走 `initializeRelicList` 按品级建池，因此只有旧存档会出现这两条现象。

**修复**：

- 新增 `RareRelicFixes.normalizePools`，并给 `AbstractDungeon.loadSave` 打后缀补丁（`RareRelicFixes$LoadedPools`）：
  读档后（此时玩家与遗物已经重建）把这两件挪回各自品级的池子。插入位置由该局种子（`Settings.seed`）决定，
  读档不会重置遗物池；玩家**已持有的遗物丢弃不放回**；Diverse 日常不放回棱镜碎片（原版在这一模式下也会把它移出池子）。
- `ShopRelicPatch.select` 增加第二道守卫 `sellable`：商店位置只接受**自身品级为商店遗物**的 id，
  旧存档里混进来的 BOSS 遗物不会再上架，也就不会以 999 金币出售。
- 不需要存档迁移标记：新开局本来就按品级建池，`normalizePools` 对健康池子是空操作（幂等）。
- 只**搬家**、不凭空补货：如果这一局的商店池已经把棱镜碎片的条目用掉（旧版把它刷在商店、你没买，条目就被消耗了），
  那它这一局不会再出现——原版的池子本来就是“条目用掉就没了”。

### 修复：ModTheSpire 前缀钩子必须显式声明实例

`EnergyManager.use(int)` 是实例方法，`EnergySpentPatch.Spend.before` 一开始只写了 `before(int e)`。ModTheSpire 是**按位置**绑定钩子参数的：实例方法会先把接收者 `$0` 传进来，因此钩子被塞进了 `EnergyManager` 而不是 `int`，补丁期直接抛
`before(com.megacrit.cardcrawl.core.EnergyManager) not found`，表现为一进游戏就加载失败。

- `EnergySpentPatch.Spend.before(EnergyManager __instance, int e)`
- `RareRelicFixes.NlothsChance.before(NlothsGift __instance, int rareCardChance)`（同一个坑）
- `PatchContractTest` 补上两条守卫：**实例方法的 prefix/postfix 钩子第一个参数必须是目标类**（返回值型 postfix 则是排在 `__result` 之后的那个），并把此前未纳入检查的 16 个补丁类全部加入遍历（补丁目标 122 → **189**）。这条守卫正是能提前抓住上面这个崩溃的检查。
- `find()` 支持“未指定参数的构造器补丁”（`BitePatch` 的构造器钩子），单构造器时不再要求写 `paramtypez`。

### 自动验证

`Java 8` 执行 `mvn clean package`：`SaturatingMath` 30302 项、既有 52+30 阈值回归、
**192 个补丁目标**（补丁方法/构造器存在性、`ExprEditor` 注入、插入定位器与字段注入、
以及实例方法钩子的实例参数绑定全部编译通过）与新增的
“第二批遗物/卡牌/能力”契约检查全部通过；遗物池修复另有 14 项断言（棱镜碎片离开商店池、小屋子进入商店池、
移动不重复、读档稳定、幂等、已持有丢弃、Diverse 不放回、无关遗物不动、3 项商店品级守卫）与对应的字节码检查；
`scripts/verify.ps1 -CheckJar` 通过 117 张唯一替换、双语字段与能量词元、
卡图与能力图标尺寸/命名、JAR 条目检查。以上均为无图形环境检查。

## 蒸汽护壁升级文本修复（2026-10-07）

**现象**：`SteamBarrier`（ID `Steam`）两档都 `exhaust = true`，但中英 `UPGRADE_DESCRIPTION` 都只写
“生成 !M! 个冰霜充能球 / Channel !M! Frost”，没有「消耗 / Exhaust」；而且 `upgrade()` 从未把
`UPGRADE_DESCRIPTION` 赋给 `rawDescription`，这段升级文本一直是**死数据**（升级后显示的其实是基础文本）。

**修复**：升级文本补回「消耗 / Exhaust」；`upgrade()` 按原版写法（同 `Chill`、`Bloodletting`）显式
`this.rawDescription = cardStrings.UPGRADE_DESCRIPTION; initializeDescription();`，顺带刷新 `!M!`。
升级后效果 = 生成 2 个冰霜充能球并消耗。`scripts/verify.ps1` 新增断言（两种语言都必须仍标注消耗），
重新逐张核对了全部 15 张带消耗的牌：标志与文本一致。

## 天鹅绒颈圈计数与洗牌触发两处修复（2026-10-07 深夜）

### 1. 天鹅绒颈圈的计数没有在战斗结束时清零

**根因**：模组用 `RelicReworkPatch.Swap` 把原版遗物包装成 `anotherspirerework.relics.ReworkedRelic`。包装类取代了原版实例，于是**它没有转发的原版钩子就等于不存在**。原版 `VelvetChoker.onVictory()` 会把 `counter` 设为 `-1`（战斗结束隐藏计数），而包装类只在 `atBattleStart()` 里 `counter = 0`：战斗结束到下一场开始之间，上一回合打出的张数会一直挂在遗物栏上，看起来就是"计数没清零"。

**修复**：给 `ReworkedRelic` 补 `onVictory()`，颈圈在战斗结束时把 `counter` 置 `-1`，与原版一致。契约测试新增断言：`ReworkedRelic.onVictory` 必须写 `counter` 字段。

**同类排查**（同一原因——包装类不转发原版钩子——可能出问题的地方，逐项核对需求）：

| 遗物 | 原版钩子 | 现状 | 结论 |
|---|---|---|---|
| 天鹅绒颈圈 | `onVictory` → `counter = -1` | 包装类未转发 | **本次修复** |
| 黑暗之血 | `onVictory` → 回复 12 生命 | 包装类未转发 | 符合需求：需求把回血改为"每场战斗第一张费≥2 攻击牌的未格挡伤害"，原版回血应被替换 |
| 黑星 | `onEnterRoom` / `onVictory`（脉冲、闪光） | 包装类未转发 | 仅视觉；计数由 `TurnRelicFixes.syncStar()` 在回合开始与渲染前同步，功能不受影响 |
| 融合之锤 | `canUseCampfireOption`（禁止锻造） | 包装类未转发 | 符合需求：requirements 只写"随机降级 4 张牌 + 每回合 [E]"，未要求禁止锻造 |
| 灵体外质 | `onEquip`/`onUnequip`（+1 能量） | 包装类未转发 | 符合需求：需求改为"每回合失去 5 金币换 [E]"，无常驻能量 |
| 破碎王冠 | `onEquip`（+1 能量）、`changeNumberOfCardsInReward` | 包装类未转发 | 符合需求：需求改为"卡牌奖励替换为遗物" |
| 蛇之戒指 | `onEquip`（手牌上限 +1） | 包装类未转发 | 符合需求：需求改为"每场战斗前 3 回合额外抽 2 张" |
| 手钻 | `onBlockBroken` | 包装类未转发 | 符合需求：需求改为"攻击伤害无视格挡" |
| 壶铃 | 无战斗结束钩子 | — | 计数是营火举重次数，必须跨战斗保留，不能清 |
| 黑星计数 | 无 | — | 全局精英击杀数，必须跨战斗保留 |

其余战斗内状态都在每场战斗开始时归零（`ReworkedRelic.turns`、`bloodUsed`、`TurnRelicFixes.potionUnlocked`），或由 `receivePostBattle()` / `receiveStartGame()` 清理（`ShuffleTriggerPatch.pendingShuffle`、`ExhaustTracker`、`OrbTrackerPatch.lastOrb`、`RelicReworkPatch.bloodActive`）。除颈圈外没有发现第二处漏清。

### 2. 战斗专注 + 深呼吸：洗牌后不触发结茧／羽化

**现象**：打出战斗专注（`No Draw`）后再打深呼吸，深呼吸只洗牌，结茧与羽化都不触发；之后**任意**其它抽牌效果（哪怕被 `No Draw` 挡掉、一张都没抽）才补触发。

**根因**：`DeepBreath.use()` 的动作顺序是

```
EmptyDeckShuffleAction → ShuffleAction → DrawCardAction
```

洗牌事件在 `EmptyDeckShuffleAction` 结束时置 `pendingShuffle`，然后**靠后面那个 `DrawCardAction` 的前缀每帧轮询**：`SoulGroup.isActive()` 为 true（洗牌动画还在飞）就一直等，动画结束后才 `fire()`。但 `DrawCardAction.update()` 第一句就是 `No Draw` 检查——它在"前缀返回"之后的同一帧立刻 `endActionWithFollowUp()` 结束自己，之后再没有任何动作轮询这个标记，于是它一直留到下次抽牌才被消费，正好对应"其它抽牌效果（即使实际没有抽牌）才触发"。

**修复**：把带保护的触发逻辑抽成 `ShuffleTriggerPatch.flush(AbstractGameAction interrupted)`，两条入口共用：

- `Deferred.before`（`DrawCardAction` 前缀）传入自身，保留"被打断的抽牌排在事件之后"的顺序；
- 新增 `ShuffleTriggerPatch.tick()`，由 `AnotherSpireRework.receivePostDungeonUpdate()` 每帧调用（沿用本模组处理延迟工作的既有位置），传入 `AbstractDungeon.actionManager.currentAction`。这样即使抽牌动作已经结束，甚至根本没有后续抽牌（`ScrapeAction`／`FastDrawCardAction`／`ForesightPower` 等自行排 `EmptyDeckShuffleAction` 的路径），只要动画播完就会触发。

顺带补上了上一轮记下的既有缺口：这些"自己排洗牌、后续不是 `DrawCardAction`"的路径以前要等下一次抽牌才触发，现在同样在洗牌动画结束时触发。

**验证**：`PatchContractTest` 调整并新增断言（`flush` 引用 `isActive`／`addToTop`／`DrawCardAction`，`before` 调用 `flush`，`tick` 调用 `flush`，`receivePostDungeonUpdate` 调用 `tick`），另外给 `ReworkedRelic.onVictory` 加了 `counter` 写入断言。

以下仍需游戏内验收：战斗最后一回合打出牌后结束战斗，颈圈计数应立即消失；战斗专注状态下打深呼吸，结茧／羽化应立即结算。

## 四项反馈修复（2026-10-07 晚）

### 1. 星系仪选牌时打开地图会强制结束选牌

**根因**：`ChooseDeckCardsEffect` 判断"选牌还在进行"的条件是 `AbstractDungeon.screen == CurrentScreen.GRID`。而原版在选牌界面按地图键时（`TopPanel`）会记下 `previousScreen = GRID`、`gridSelectScreen.hide()`，再由 `DungeonMapScreen.open()` 把 `screen` 改成 `MAP`。于是地图一开就被当成"选牌结束"：

- `selectedCards` 里的牌当场被 `apply()` 加进牌组，并且保留选牌时的金色发光——原版只有"非任意张数"那条分支会 `stopGlowing()`，而本选牌用的是"任意张数"分支；
- effect 立即 `isDone`；选区界面是原版自己恢复的，关闭地图后仍能点选，但再没有代码去读 `selectedCards`，所以点确定毫无效果；
- 读档时这些状态都由存档重建，异常自然消失。

**修复**：该分支改为等待 `AbstractDungeon.isScreenUp` 变 false 才算结束（`closeCurrentScreen()` 对 GRID 走 `genericScreenOverlayReset()`，只有 `previousScreen == null` 时才把 `isScreenUp` 置 false），地图／牌组界面在上面的整个往返期间都不动 `selectedCards`。另外加入牌组前补 `stopGlowing()`／`untip()`／`unhover()`，并让 `browsingCards()` 把 `MAP` 也算作"正在浏览"，避免拾取时把选牌界面压在玩家正看着的地图上。

### 2. 羽化选牌时机回到"洗牌后立刻触发"

**根因**：触发点挂在后续抽牌 `DrawCardAction.update()` 的前缀上，但洗牌分支排入的抽牌动作（`DrawCardAction(tmp, followUp, false)`）已经排在队首。补丁只把 `SeekAction` 用 `addToTop` 塞进队列，而 `GameActionManager` 要等 `currentAction.isDone` 才会取下一个动作——正在跑的抽牌不会被中断，于是界面出现在"剩余抽牌量全部结算完"之后，与需求的"抽牌直到洗牌 → 弹出选牌 → 加入手牌 → 结算剩余抽牌量"不符。

**修复**：触发时取出这个抽牌动作的剩余张数（`amount`），清零它并把一份 `new DrawCardAction(remaining, false)` 放回队首，然后才 `fire()`；事件排的动作又插在这份抽牌之上，队列因此成为 `[选牌动作…, 剩余抽牌]`。等待 `SoulGroup.isActive()` 变 false 的逻辑保持不变，洗牌动画仍然完整播完才触发。上一版 README 里"特效在动画播完后触发，仍在剩余抽牌之前"的说法，现在才真正成立。

### 3. 涂毒 / 死吧死吧死吧 的 buff 标题

**根因（有日志）**：打开能力列表时日志出现

```
[ERROR] PowerString: anotherspirerework.powers.ShivAllEnemiesPower not found
[ERROR] PowerString: anotherspirerework.powers.ShivPoisonPower not found
```

紧邻的栈是 `loadout.screens.PowerSelectScreen$PowerButton.<init>` 反射 `powerStrings` 抛 `NoSuchFieldException`——能力列表按这个**字段名**反射取标题。本模组其余 14 个 power 都写作 `private static final PowerStrings powerStrings = ...`，只有这两个例外（`ShivPoisonPower` 字段名叫 `strings`，`ShivAllEnemiesPower` 没有该字段），标题因此取不到本地化文本。

**修复**：两个类统一为 `powerStrings` 字段（`ShivAllEnemiesPower` 补上）。标题就是卡名：`PowerStrings.json` 中 `ShivPoison` = 涂毒 / Envenom，`ShivAllEnemies` = 死吧死吧死吧 / Die Die Die；描述按要求未改动。

### 4. 重编程

`Reprogram` 已是能力牌（`CardType.POWER`），但仍留着 `this.exhaust = true;`，中英描述也各自带着 ` NL 消耗 。` 与 ` NL Exhaust.`。现已移除该标志与两处词条，其余不变（2 费、失去一个充能球栏位、力量/敏捷 2→3）。

### 顺带与验证

- `PatchContractTest` 新增 `powerTitleAndReprogramRegression()`：断言 `Reprogram` 构造函数不再写 `exhaust`、两个 power 暴露 `powerStrings`、选牌 effect 的 `update` 读 `isScreenUp`；洗牌触发的断言要求 `flush` 引用 `addToTop` 与 `DrawCardAction`（时序逻辑已抽到 `flush`，见上一节）。
- `verify.ps1` 新增：两个 buff 标题必须等于对应卡名、`Reprogram` 描述不得含 `Exhaust`/`消耗`、每个 `extends AbstractPower` 的类都必须声明 `powerStrings` 字段。
- 构建验证：`mvn -f pom.xml clean package` 在 **Java 8** 下 `BUILD SUCCESS`（122 个补丁目标与上述全部断言通过），`verify.ps1 -CheckJar` 通过。注意用 JDK 25 跑 `mvn package` 会在 `postfixBindingRegression()` 的 `CtClass.toClass()` 处抛 `NullPointerException`（javassist 的 `DefineClassHelper` 在新 JDK 上取不到 `defineClass`），与本轮改动无关，换 Java 8 即可。
- 产物已复制到 `…\SlayTheSpire\mods\anotherspirerework.jar`（pom 的 `mod.deploy.skip=true` 默认不部署）。以下场景仍需游戏内验收：选牌中开／关地图后继续选牌并确认、加入牌组卡牌的外观、一次抽牌跨洗牌时羽化的"先选牌后剩余抽牌"。

## 根因修复：复制补丁的返回值参数顺序（2026-10-07）

**现象**（启用模组时）：永久牌组滚动时卡牌乱飘、退出后飞回手牌；战斗中消耗一张牌，永久牌组里也出现空位；下一场抽到该牌时只剩发光底盘。

**根因（已用实验证实，非推测）**：勺子的"复制继承去消耗"补丁挂在 `AbstractCard.makeStatEquivalentCopy()` 上，原先写成：

```java
public static AbstractCard after(AbstractCard __instance, AbstractCard __result)   // 错误
```

我用随附的 ModTheSpire 补丁器对测试类应用了同样的 Postfix，再反编译生成的字节码，两种写法的调用序列**完全一致**：

```
aload_2                          // $_  = 方法返回值（新副本）
aload_0                          // $0  = 实例（源卡牌）
invokestatic ...after(Object, Object)
```

即 **ModTheSpire 按"先返回值、后实例"的位置传参，与参数名无关**。因此上述写法里 `__instance` 实际是副本、`__result` 实际是**源卡牌**，`return __result` 就把源卡牌当副本交了回去：

- 战斗牌组由 `makeSameInstanceOf()`（内部调用它）建立 → 与永久牌组**共用对象**；
- 战斗中消耗会移动该对象 → 永久牌组页面出现空位；
- 该对象带着战斗中的淡出等残留状态 → 下一场抽到时不可见，只剩发光底盘；
- 多利之镜同样调用它 → 复制出的牌也异常。

实验输出（`result-first` 正确、`instance-first` 复现 bug）：

```
[instance-first] make() returned the source card itself? true      ← 复现
[result-first]   make() returned the source card itself? false     ← 正确写法
```

**修复**：改为 `after(AbstractCard __result, AbstractCard __instance)`，只修改并返回副本；同时撤销上一轮为绕开该问题而临时引入的"按卡牌身份集合继承"，恢复为**按源卡牌对象**判定，因此只有当时选中的那几张会继承去消耗。

**新增两道自动防护**：

- `PatchContractTest.postfixBindingRegression()`：用 ModTheSpire 真实补丁器给测试类打上 Postfix，断言"返回值在前、实例在后"（结果类型与实例类型故意不同，写反会直接编译失败），并检查模组真实钩子的形状；随 `mvn package` 运行。
- `verify.ps1`：扫描全部源码，**任何有返回值的 `@SpirePostfixPatch` 必须把 `__result` 声明为第一个参数**；这正是能在构建期拦住本次 bug 的检查。

### 这轮之后仍保留的取舍

| 项目 | 取舍 |
|---|---|
| 洗牌触发特效／勺子与星系仪选牌界面 | 上一轮为"动画干扰"假设加入的"浏览牌堆时不触发／不抢屏"仍保留：仅**推迟**到界面关闭后，不取消效果。与本次根因无关，如果你希望完全恢复原时序，可以移除 |
| 医药箱／蓝蜡烛 | 浏览牌堆时抽到状态／诅咒牌会推迟处理；若该牌在界面关闭前已离开手牌，这次自动处理跳过 |
| 复制继承判定 | 已恢复为按源卡牌对象判定，只有被选中的牌会继承去消耗；读档仍按"ID+升级+misc 张数"精确恢复 |

## 复制钩子严格化（2026-10-07，已被上面的根因修复取代）

反馈确认 bug 消失后，又定位到一个**可能会重新引发同类问题**的写法并已修正：

- 勺子用于"复制继承去消耗"的补丁挂在 `AbstractCard.makeStatEquivalentCopy()` 上。ModTheSpire 对**有返回值的 postfix** 的约定是：补丁方法的**第一个参数按位置接收原返回值**（见 `ModTheSpire.wiki/SpirePatch.md`：返回类型非 void 时，第一个同类型参数拿到原返回值）。原先的写法把 `AbstractCard __instance` 放在第一位，一旦按位置绑定，`__result` 就会落到"源卡牌对象"上，钩子返回值就会**把源对象当成复制结果交回去**——战斗牌组、抽牌、双持、发现等全部会与永久牌组共用对象，于是"战斗中消耗一张牌，永久牌组里也消失；下一场抽上来只有发光底盘"完全吻合。
- 现在改为**只取 `__result` 一个参数**：无论按位置还是按名称绑定，拿到的都只能是复制结果，永远不可能返回源对象。判定改为按身份（卡牌 ID + 升级次数 + misc）集合 `REMOVED` 命中，该集合由勺子选牌、读档恢复、存档扫描三处维护。
- 契约测试新增断言：`Copies.after` 只能有 1 个参数且类型为 `AbstractCard`，防止以后有人再把它改回带 `__instance` 的形式。

### 这次修复带来的取舍

| 项目 | 取舍 |
|---|---|
| 复制继承的判定 | 由"按对象"改为"按身份"。因此用**等价复制**产生的同名同升级卡（战斗牌组、多利之镜、双持、发现等）会一并继承"不消耗"；商店／奖励的新卡走 `makeCopy`，不受影响。若只想让当时选中的那几张不消耗，需要另做方案（会重新引入读取源对象的需求，风险更高） |
| 洗牌触发特效 | 打开任何界面（牌组／弃牌堆／消耗堆／抽牌堆／单卡检视）期间不结算，**推迟到界面关闭后**；战斗开始/结束时清空待处理，避免跨战斗错位。效果本身不取消 |
| 医药箱／蓝蜡烛 | 浏览牌堆时抽到状态／诅咒牌，消耗与抽牌同样推迟；若该牌在界面关闭前已离开手牌（例如被打出），这次自动处理会跳过 |
| 勺子／星系仪选牌界面 | 不抢占正在浏览的牌堆界面，关闭后才弹出；商店与奖励界面不受影响，仍是拾取即弹 |

以上都不改变效果最终结果，只改变时机。

## 牌组界面干扰撤回（2026-10-06 深夜）

反馈现象：战斗中或战斗外打开右上角**永久牌组界面**时，刚加入卡组的牌（多利之镜复制、抽到的手牌）像是卡在界面里，退出时又飞回手牌，滚轮滚动时还有卡会乱飘。

核查结论（据实说明）：

- **卡图补丁只做绘制**：`CardArtLoaderPatch` 只在原版画卡面的位置画你的图片，不读写卡牌坐标、不改变缩放、不移动卡牌，也没有补丁挂在任何牌组界面的 `open()`／关闭／滚动逻辑上。因此它不是“卡组显示逻辑”的改动来源，按你的要求**保留**。
- 原版永久牌组界面会直接移动 `masterDeck` 里的真实卡牌；正在播放的“获得卡牌”（多利之镜、星系仪）与“抽牌”动画会同时驱动同一张牌的坐标——两者叠加就会出现“卡住／乱飘／退出时飞回原位”。
- 模组此前确实有几处会在**你打开牌组界面的同一时间**安排抽牌或开启选牌，从而制造这种叠加。

本轮撤回／修正的内容（只动这一处，其余保留）：

- **洗牌触发特效**：只要有一层界面打开（牌组界面、卡牌检视等），就不再触发；改为保持待处理状态，等界面关闭后再结算。能量、抽牌与羽化选牌都会等。
- **医药箱／蓝蜡烛**：抽到状态／诅咒牌时若正在浏览牌堆，不再立刻消耗并抽牌，而是记下来，等界面关闭后再处理。
- **勺子／星系仪选牌界面**：不再强占正在浏览的牌组界面；检测到牌组、弃牌堆、消耗堆、抽牌堆或单卡检视界面时等待，界面关闭后才弹出。

以上三处之外没有改动：自定义卡图、勺子张数记录、乱战显示、虚无关键词等全部保留。`verify.ps1` 与补丁契约检查新增了这三处延迟入口的断言。

仍需你确认（我这边无法图形环境复现）：如果**只**用多利之镜且不涉及上述任何流程时仍然出现，那应属原版“获得卡牌飞行动画与牌组界面同时驱动同一张牌”的表现；请告诉我具体是哪张牌、当时是否刚抽到／刚获得，以及关闭本模组是否仍会出现，我再继续收敛。

## 反馈修复与卡图交接（2026-10-06 晚）

**本模组不再自行处理卡图。** 已删除上一轮的 `CardArtPatch`（不再叠加旧卡框、不裁切、不缩放、不补绘），改由作者提供图片。代码只负责“有图就用、没图保持原版”。

### 需要你提供的卡图

放在这两个位置之一（都会识别）：

```
AnotherSpireRework\src\main\resources\anotherspirerework\images\
AnotherSpireRework\src\main\resources\anotherspirerework\images\cards\
```

- 放大图 **500 × 380**：`<名字>.png`（当前仓库用的就是这种）
- 普通卡图 **250 × 190**：`<名字>.png`，与放大图二选一即可

**只给放大图就够**：卡面会用这张 500×380 的图缩放到 250×190 显示（两者本来就是同一画面、同一相对位置），放大界面也用它；反过来只有 250×190 时放大界面会放大显示。图片按整张采样，不需要额外裁切。1× 与 2× 若同时存在，1× 优先用于卡面、2× 优先用于放大界面。

`<名字>` 可用卡牌 ID 去掉空格（`DieDieDie`）或原版图片文件名（`die_die_die`，当前仓库用的就是这种），两种都识别：

| 卡牌 | 当前类型 | 文件名 |
|---|---|---|
| 跃跃欲试 | 技能 | `pummel.png` / `Pummel.png` |
| 乾坤一掷 | 能力 | `unload.png` / `Unload.png` |
| 死吧死吧死吧 | 能力 | `die_die_die.png` / `DieDieDie.png` |
| 熔化 | 技能 | `melter.png` / `Melter.png` |
| 核心电涌 | 技能 | `core_surge.png` / `CoreSurge.png` |
| 重编程 | 能力 | `reprogram.png` / `Reprogram.png` |
| 结茧 | 能力 | `chrysalis.png` / `Chrysalis.png` |
| 羽化 | 能力 | `metamorphosis.png` / `Metamorphosis.png` |
| 暴雪 | 技能 | `blizzard.png` / `Blizzard.png` |

暴雪已按此命名提供卡图并会被加载；**暴雪的机制与数值仍未改动**（只换卡图）。其余卡牌如需换图，按同样命名放入即可，代码无需改动。改图后重新 `mvn package` 并重启游戏生效；两张尺寸都不存在时自动回退原版图集。

`verify.ps1` 会检查每张卡图必须是 250×190 或 500×380，并逐张打印它被哪张卡使用（例如 `Card art 'blizzard.png' -> Blizzard`）；名字拼错时会给出警告而不是静默忽略。

### 本轮修复

- **洗牌特效不再打断洗牌动画**：`EmptyDeckShuffleAction`／`ShuffleAllAction` 结束只标记“有待处理洗牌”，真正的触发点移到后续抽牌等待 `SoulGroup.isActive()` 变 false 的那一刻（原版抽牌本来就会等待动画）。特效在动画播完后触发，仍在剩余抽牌之前。
- **重启 + 羽化顺序修正**：重启会先把手牌回抽牌堆再洗牌，现在等待整套流程（含 PutOnDeck 的飞行动画）结束才触发，不再出现“先选弃牌堆、后洗手牌”。
- **乱战**：能量数改由 `amount` 承载（原版会存档，重读不丢），描述显示“你每抽 10 张牌，获得 n [E]”；图标右下角改显当前已抽张数（含 0，覆盖 `renderAmount`），卡面与能力文本中的 `#b` 已去除。
- **冻结之眼的虚无**：中文关键词必须独立成词，改为 ` NL 虚无 。`（`虚无。` 会被解析成一个未知词，永远不高亮）。英文保持 ` NL Ethereal.`，原版解析器会去掉词尾标点。拾取与失去遗物时都会同步牌组内已有卡牌。
- **奇怪的勺子 / 星系仪真正生效**：两者原本把选牌做成战斗 Action，而 `GameActionManager.addToBottom` 只在战斗房间接收动作，商店购买时被直接丢弃。现改为 `ChooseDeckCardsEffect`（`AbstractDungeon.effectList`，任何房间都会更新）驱动原版选牌界面。
- **奇怪的勺子**：同时用 `ignoreRelic("Strange Spoon")` 关掉原版 50% 不消耗；移除的消耗记录改为**精确到张数**：存档时扫描牌组，按"卡牌 ID + 升级次数 + misc"（原版存档唯一保留的三项）写下"该身份有几张被去掉了消耗"，读档后只对这若干张重新应用（相同的重复卡不会互相牵连），战斗牌组复制与效果复制通过"这张牌不再消耗、而原版版本消耗"来识别并继承。
- **星系仪**：30 张候选只在开始时生成一次（原先每帧重新随机），改为任意张数选择，选中卡用原版 `ShowCardAndObtainEffect` 加入牌组，保留获得动画。
- **壶铃包装实例**：举重上限同步为 5 次，不再出现原版实例 5 次、包装实例 3 次的不一致。
- 自动验证新增：洗牌触发必须引用 `SoulGroup.isActive`、拾取界面为 effect 而非 action、勺子复制/读档钩子、卡图候选名、中英“消耗”文本清理、中英关键词分隔符。

## 新增卡牌与遗物（2026-10-06）

本轮按最新 `requirements.txt` 补齐标为“新增/修改”的条目，全部沿用原版 ID 与替换方式（乱战=Mayhem、深谋远虑=Thinking Ahead、忍术卷轴=Ninja Scroll、两仪=Yang、英雄宝典=Enchiridion、机械臂=Inserter 等），因此没有注册任何新卡池或遗物池。

- 新增7张卡牌重做：雷霆打击、乱战、深谋远虑、秘密技法、秘密武器、结茧、羽化。雷霆打击在打出时先固定“本场战斗已生成过的闪电充能球数”，再逐个生成闪电球并随机造成伤害，新生成的球不会反过来喂给本次结算；乱战用 `ScuffleDrawPower` 计数每抽10张牌给能量，能力图标显示叠加数、说明显示已抽张数；深谋远虑先抽牌再把手牌放回抽牌堆顶；秘密技法/秘密武器按类型从抽牌堆取1（升级2）张并保留消耗；结茧与羽化改为能力牌，分别通过 `ShuffleEnergyPower`／`ShuffleSeekPower` 响应洗牌。
- 洗牌事件由 `ShuffleTriggerPatch` 在 `EmptyDeckShuffleAction`／`ShuffleAllAction` **结算完成**时触发，而不是像原版遗物钩子那样在动作构造时触发。这样羽化的选择界面正好出现在需求要求的顺序上：抽牌直到洗牌 → 弹出选牌 → 加入手牌 → 继续结算剩余抽牌。为避免同一张牌触发两次，没有接入 `ShuffleAction`（深呼吸与重启都会先排队上面两个动作之一）。
- 新增10项遗物改动：忍术卷轴（每回合一张小刀，替换开战三张）、两仪（攻击给临时敏捷、技能给临时力量）、英雄宝典（三选一能力牌，本回合0费，可跳过）、医药箱与蓝蜡烛（抽到状态牌消耗并抽一张／抽到诅咒牌消耗，保留原版打出效果）、奇怪的勺子（拾起时选最多2张移除消耗，替换原版50%不消耗）、星系仪（10/10/10三档任意张加入牌组，替换原版4次卡牌奖励）、冻结之眼（打击与防御获得虚无）、机械臂（每回合一个充能球栏位）、套娃（洗牌时抽一张牌，替换宝箱额外遗物）。
- 大小调整：大锅由2个药水栏位改为1个；壶铃举重上限由3次改为5次（休息处选项与文案同步）；黑暗之血改为每场战斗第一张费≥2的攻击牌，不再每回合重置；勇气投石索文案补上“每场战斗开始时”。
- 第四幕（心脏层）生成限制：需求的27件遗物在 `actNum >= 4` 且非无尽模式时不再生成。不覆盖 `canSpawn` 的6件走 `AbstractRelic` 基类补丁，声明了 `canSpawn` 的21件逐个打前缀补丁，避免基类补丁被子类覆盖绕过。
- 无色选牌“跳过”：发现、无色药水、工具箱、尼尔里的典籍与外来影响都走 `CardRewardScreen.customCombatOpen`，补丁统一打开跳过键；普通卡牌奖励与观者的“抉择”界面不受影响。
- 改类型卡牌的原画裁切修复：攻击/技能/能力三种卡框的画窗宽度不同（攻击约16px边饰、技能约20px、能力是更小的椭圆窗），换框后原画会露出来一截或被多切掉一条。上一轮用 `CardArtPatch` 叠加旧卡框来还原裁切，**该做法已在下面的“反馈修复与卡图交接”中撤销**，改由作者提供卡图，代码只负责加载与回退。
- 自动验证：Java 8 执行 `mvn clean package`，123个补丁目标（含新遗物、洗牌事件、跳过与卡图加载补丁）通过契约检查，新增卡牌/能力/遗物的动作契约、第四幕27件清单与既有52+30项阈值回归全部通过；`verify.ps1 -CheckJar` 检查双语字段与能量词元、96张唯一替换、7个新卡牌类与全部顶层类已打包。以上均为无图形环境检查。
- 需游戏内验收：羽化选牌界面与剩余抽牌的结算顺序、结茧/套娃在深呼吸与重启下的触发次数、星系仪30张选牌界面与卡组写入、奇怪的勺子读档后是否保持无消耗、冻结之眼在打击/防御上的虚无文本与回合结束消耗、医药箱/蓝蜡烛的抽牌连锁、英雄宝典三选一、忍术卷轴手牌满时的处理，以及改类型卡牌的卡面观感。默认不部署；升级前备份存档。
- 暴雪的机制、费用与集中数值本轮未做修改。

## 卡牌新增与修改（2026-10-05）

- 按最新 requirements.txt 完成13项：铁斩波、狂暴、盛怒、钢铁风暴、暴雪、天眼，以及地狱之刃、死吧死吧死吧、涂毒、声东击西、斗篷与匕首、全神贯注、堆栈。
- 铁斩波3/5伤害，保持原有结算方式：先获得等同于卡面攻击数值的格挡，再造成伤害；格挡不依赖敌人的实际生命损失。
- 狂暴2费、每回合1/2能量，无自身易伤；盛怒1/0费、满足本回合消耗条件时获得3能量；全神贯注固定弃3张，获得2/3能量。
- 钢铁风暴接收原死吧死吧死吧的消耗堆小刀复制效果与动态计数；后者改为2/1费能力，小刀群攻并生成3张小刀。涂毒使小刀附带1/2中毒并生成1张。
- 小刀群攻使用原版逐敌伤害计算，与精准和乾坤一掷兼容；玻璃刀刃在小刀造成实际生命伤害后提供格挡。涂毒在小刀攻击后施加中毒（攻击被格挡也可施加，人工制品正常抵消）。群攻能力重复使用不叠加攻击次数。
- 地狱之刃、声东击西复用原版按卡牌类型的 DiscoveryAction，当前角色战斗牌池三选一、本回合0费、消耗。
- 斗篷与匕首在抽牌堆原位置替换选中牌，不触发消耗，也不改永久牌组；不足指定数量时替换全部，空牌堆不操作。堆栈改按抽牌堆计数并保留原版动态格挡显示。
- 双语文本、衍生牌预览、89张库替换与资源验证同步更新。验证脚本不再依赖不存在的旧工程。
- 需游戏内验收：三选一与牌堆选择界面、手牌满时生成、小刀群攻/附毒/精准/乾坤一掷/玻璃刀刃联动、时间吞噬者、心脏限伤、致命伤害格挡及存档读取。默认不部署；更新前备份存档并结束进行中的战斗。
- 自动验证使用 Java 8 执行 Maven clean package：算术30302项、既有遗物/回合边界检查、新卡牌动作与升级结构契约及实际JAR补丁接口检查；verify.ps1 -CheckJar检查双语字段/能量词元、89张唯一替换和全部顶层类打包。以上均为无图形环境验证，不等于游戏内实测。

## 回合遗物与添水修复（2026-10-03）

- 后续反馈：长蛇戒指的闪光与额外抽牌共用前三回合条件，第四回合起不再执行原版无条件闪光；不改变已正常的基础抽牌量。
- 黑星增加原版遗物角标计数器，显示本局累计精英击杀数（不封顶于5），拾取、胜利、读档和显示时同步；获得前的击杀也计入。

- 壶铃：原版实例在原有力量之外，按举重计数提供等量敏捷；包装实例不重复结算。
- 棱镜碎片：复用原版Boss遗物及长蛇戒指的拾取字段逻辑，增加 `energyMaster` 和 `masterHandSize` 各1；不再每回合追加加费/抽牌动作。
- 长蛇戒指：取消原版永久增加抽牌量，独立计数每场战斗前三回合，各额外抽2张；不依赖遗物钩子后才自增的原版回合计数。
- 添水：原版与包装实例共用锁定状态，战斗开始重置。仅药水菜单的主动丢弃分支解锁；饮用、投掷和仙灵药水消耗不解锁。战斗外不限制。
- 黑星：替换原版额外精英遗物奖励为本局击败至少5个精英后，每回合获得1能量。全局记录不依赖持有黑星，使用BaseMod保存；旧存档以原版前三幕击杀数兜底。
- 旧存档一次性迁移：已持有棱镜碎片补上基础能量/抽牌量；迁移标记保存后不会重复应用。原版长蛇戒指旧存档可能仍保存着永久+1抽牌，存档不保存实例类型，无法可靠区分包装版是否加过该值，因此不猜测扣除，请在新的一局验收。升级前请备份存档；不支持从更新版倒退到旧版再升级的混用存档。
- 验证新增30项回合/药水/精英阈值用例、丢弃分支字节码及棱镜原版字段检查。仍需游戏内验收，不宣称已完成图形实测。

## 遗物反馈修复（2026-10-03）

- 痛楚印记、大锅、天鹅绒颈圈添加原版类直接补丁，原版实例与重写实例共用同一行为，避免只换描述而保留原效果。
- 痛楚印记战斗开始仅安排两张伤口进入弃牌堆的动作。
- 天鹅绒颈圈允许第七张及后续卡牌，超过六张的下一回合扣一能量；计数在回合开始重置。
- 大锅先增加两个药水栏位（同时扩展药水列表），再走原版药水奖励界面；领取界面剔除临时卡牌奖励，与破碎金冠同时持有时不额外产生遗物。
- 神圣树皮按最新需求改为基础额外一能量，回合开始实际药水少于两瓶时扣一能量，空药水栏不计数。中英描述同步更新。
- 破碎金冠不再在卡牌奖励构造期间清空 `cards`；奖励列表定位前使用原版遗物奖励构造函数替换，避免 `setupItemReward` 的 `cards.size()` 空指针，并初始化完整遗物命中框。
- 自动验证包含52个阈值用例及动作/构造路径的字节码结构检查；这不等于图形界面的游戏内实测。

升级前备份存档，优先在新的一局验收：已持有神圣树皮的旧存档不会再次触发拾取，保存的基础能量可能仍是旧值；本次不自动改写旧存档能量。大锅增加栏位只发生在拾取时，不会因更新补发。

## 2026-10-03 更新

- 精巧刺击：非空手牌始终打开可选零张的弃牌界面，不再在手牌不超过三张时自动全弃。
- 死吧死吧死吧：小刀复制逐张结算后再安排下一张，时间扭曲仍正常计数、结束回合和加力量，但不取消后续复制；目标死亡后停止。
- 新增陨石打击重做：5费，30伤害，生成3/4个等离子球。
- 实现 `requirements.txt` 中 19 项遗物改动，保留原版 ID 和图片。
- 融合之锤随机降级最多四次，每次一级，允许重复选中灼热攻击；不再禁止休息处升级。
- 化学物X、李家华夫饼不满足条件时留在可存档的商店遗物池中，后续生成时重新检查。
- 大锅制作药水使用角色可获得药水列表，果汁双权重仅作用于这五瓶药水；通过原版奖励界面领取。
- 灵体外质仅在金币至少为5时支付并提供能量，可在第一、二幕Boss宝箱生成；恢复正常获取金币。
- 破碎金冠每份卡牌奖励改为一件随机普通/罕见/稀有遗物，不再提供原版额外能量。
- 手钻仅让玩家的普通攻击伤害绕过敌人格挡和坚不可摧，不影响中毒/荆棘，也不消除敌人格挡。
- 添水每场战斗重新锁定药水，丢弃一瓶后解锁；包括鲜血药水、果汁和自动复活的仙灵药水。战斗外不限制。
- 黑暗之血使用本回合实际费用至少为2的第一张攻击牌，按各段实际生命伤害回血；费用为X的攻击牌不计入。
- 邪教徒头套、送货员保持原描述。
- 遗物本地化按需求原文改写主句，并改用原版遗物标注规范（`#r卡名`、`#g遗物名`、`#y遗物`，区别于卡牌的 `*卡名`）；需求中以 `#` 标注的补充说明（生成条件、果汁双权重、坚不可摧、战斗外药水、一举一力一敏、稀有度构成）不进描述文本。陨石打击文案与原版 `Meteor Strike` 逐字一致，未改动。

依赖不在默认 Steam 目录时，用 `-Dlocal.dependencies` 指向同时包含 `desktop-1.0.jar`、`ModTheSpire.jar` 与 `BaseMod.jar` 的目录：

```powershell
mvn -f pom.xml '-Dlocal.dependencies=<依赖目录>' clean package
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify.ps1 -CheckJar
```

新增无图形环境的补丁契约检查：使用实际依赖JAR验证目标方法、插入定位器、字段及Instrument产生的字节码。
这不能替代ModTheSpire启动及游戏内验收。需重点实测时间吞噬者跨12/24张牌、心脏限伤、药水丢弃、商店补货、Boss遗物替换、休息处举重和降级。


<a id="maintenance" name="maintenance"></a>

## 实现与维护参考

> 本节由原 README 的机制说明、验证流程与硬性规则移入，供维护时查阅。改动清单见
> [README.md](README.md)（中文）与 [README.en.md](README.en.md)（English）。

### 重写版说明

工程使用独立包名、资源目录和 mod ID `anotherspirerework`，原版卡牌 ID 与效果沿用原有基线。

实际重构：集中卡牌替换表、独立饱和算术工具、临时伤害/力量的 finally 恢复、语言大小写转换独立于系统区域设置、
追踪状态重置，以及移除未使用的 StSLib 构建依赖。复杂补丁及各卡牌机制保留原实现。

### 替换机制

`patches/CardSwapPatch` 在 `CardLibrary.initialize()` 之后重写 `CardLibrary.cards`：把 147 个条目换成
`anotherspirerework.cards.<color>.<Name>`，**保留原版 cardID 与原版图片路径**，并带过 `isSeen`。
游戏所有取卡路径（`CardLibrary.getCardList`、`AbstractDungeon.getCardFromPool`、`initializeStarterDeck`…）
都读这张表，所以替换一处即全局生效。事件里 `new Bite()` 这类**绕过卡库的直接构造**由 `patches.BitePatch` 单独补丁。
全部沿用原版 cardID，因此没有注册任何新卡池。

### 卡图

`patches.CardArtLoaderPatch` **只做绘制**：有图就画，没图回退原版图集，不裁切、不缩放、不动卡牌坐标。

- 位置：`src/main/resources/anotherspirerework/images/` 或 `.../images/cards/`。
- 尺寸：卡面 **250×190**、放大界面 **500×380**，给其中一个即可（另一个按整图缩放使用）。
- 文件名：卡 ID 去空格（`DieDieDie.png`）或原版图片名（`die_die_die.png`），两种都识别；`_p` 后缀表示放大图。
- 改图后重新 `mvn package` 并重启游戏。

### 能力图标

`patches/PowerArtLoaderPatch` 只覆盖**本模组自己新增的能力**（原版能力保持原版图标），有图就换、没图保持现状：

- 位置：`src/main/resources/anotherspirerework/images/powers/`。
- 尺寸：`<名字>_48.png`（48×48，buff 栏小图标）、`<名字>_128.png`（128×128，获得/触发时的放大闪光）；
  **只给 128 即可**，48 由 128 自动缩放生成；也可分别提供两档。
- 文件名：能力 ID 去掉 `anotherspirerework:` 前缀（如 `Nirvana_128.png`），或能力类名（`NirvanaCounterPower_128.png`）。
- 完整清单见根目录 `ART_ASSETS.md`（含全部卡图可替换文件名）。

### 本地化

中英 `CardStrings` / `PowerStrings` / `RelicStrings` 都按 `anotherspirerework:<原版ID>` 建键，不覆盖原版字符串。
新增关键词为 `Mark`（印记）与 `Sly`（奇巧）；其余关键词沿用原版写法，保证高亮与提示正常。
中文的 ` NL ` 空格、`#`/`*` 标注与关键词边界不要机械删除；JSON 能解析不等于卡面渲染正确。

### 遗物机制

与卡牌同一范式：**一件遗物一个类**。

1. **替换**：`patches.RelicSwapPatch` 在 `RelicLibrary.initialize()` 之后把原版原型换成
   `anotherspirerework.relics.<名称>`（45 件）。替换发生在原型表（`sharedRelics` / `redRelics` /
   `greenRelics` / `blueRelics` / `purpleRelics`）、品级列表和颜色列表上，并带过 `isSeen`；游戏所有获取
   路径都走 `RelicLibrary.getRelic(id).makeCopy()`（卡池、宝箱、奖励、商店、事件、读档），所以替换一处
   即全局生效。品级改变（棱镜碎片 BOSS、小屋子 SHOP）直接写在各遗物构造函数里，替换时同步移入对应品级列表。
2. **继承**：每件遗物的类 `extends com.megacrit.cardcrawl.relics.<原版类>`，只覆写行为改动的钩子；
   **未覆写的原版钩子自动保留**——这是与旧包装类的关键区别（包装类不转发的钩子等于不存在）。
   `makeCopy()` 返回本类实例。原版写在别处的行为（`hasRelic` 判断、伤害管线、奖励界面、洗牌事件）由该
   遗物类里的嵌套 `@SpirePatch` 负责，例如 `HandDrill`、`Ectoplasm`、`Sozu`、`TwistedFunnel`、`TheSpecimen`。
3. **文本**：`getUpdatedDescription()` 返回 `AnotherSpireRework.getRelicDescription(relicId)`。原版类自己
   覆写 `updateDescription()` 的五件（融合之锤、天鹅绒颈圈、灵体外质、破碎王冠、添水）必须一并覆写，
   否则读档后会被原版文案覆盖；邪教徒头套、化学物 X、李家华夫饼、送货员、瓶装三遗物刻意保留原版文本。
   多行描述（勺子/星系仪/星盘/小屋子）用 `getRelicDescription(relicId, 1)` 作选牌界面标题。
4. **直接构造**：N'loth 事件直接 `new NlothsGift()`，由 `relics.NlothsGift$NlothEvent` 的仪器补丁换成新类；
   其余原版内容都经由 `RelicLibrary.getRelic` 获取。
5. **不进第四幕（心脏层）的 27 件遗物**：仍由 `patches.ActFourRelicBlockPatch.BLOCKED` 清单 + `canSpawn`
   后缀/前缀处理（自己声明 `canSpawn` 的 21 件逐个打前缀）。
6. **条件生成**：化学物 X、李家华夫饼的条件写进各自 `canSpawn()`；瓶装三遗物的幕数门槛也写进
   `canSpawn()`，并通过 `relics.KeepInPool` 告诉 `ShopRelicPatch`「这是暂时不满足，留在池里」，
   不消耗本局机会。其余条件仍按原版处理。
7. **跨遗物规则**留在 `patches/`：`RelicTierPatch`（旧存档池修复）、`ShopRelicPatch`（池抽取）与
   `ShopPricePatch`（商店降价）；它们只读遗物 ID/品级与 `canSpawn()`，不包含单件遗物的行为。

遗物描述放在 `localization/eng|zhs/RelicStrings.json` 的 `anotherspirerework:<原版遗物ID>` 键下，
不覆盖原版字符串。遗物标注规范**与卡牌不同**：以 `#r卡名`、`#g遗物名`、`#y遗物` 标注（卡牌才用 `*卡名`）。
需求中以 `#` 标注的补充说明（生成条件、隐藏效果等）不进描述文本。
不进第四幕的 27 件清单见 [README.md](README.md) §2。

### 配置开关与涅奥遗物

**开关**（`config/Config`）：7 个键 `cards`、`relics`、`neow`、`bugFixes`、`caps`、`shopPrice`、`actFourBlock`，
`SpireConfig("anotherspirerework", "config")` → `<启动器配置目录>/anotherspirerework/config.properties`
（Windows `%LOCALAPPDATA%\ModTheSpire\`）。`SpireConfig.getBool` 就是 `Boolean.parseBoolean(getString(key))`，
**缺键返回 false、无法解析的值也一律 false**，所以值不由它来判：`load()` 第一次打开文件时逐键播种 `true` 并
`save()`，随后把每个键读成 `boolean` **快照**——只认 `true` / `false`（忽略大小写与首尾空白），其它按开并记 WARN；
读盘失败记 WARN 并按全开，绝不因配置崩启动。`get()`、7 个 getter 与 `content()` **只读快照**（抽牌、每帧的
`receivePostDungeonUpdate`、`ShuffleTriggerPatch.flush` 因此不碰文件），`set()` 只写 `SpireConfig` 并 `save()`、
**不动快照**，所以「面板改完 → 本次会话行为不变 → 下次启动才生效」这条承诺才成立。快照在 `AnotherSpireRework`
构造器里读一次，早于 `CardLibrary.initialize` / `RelicLibrary.initialize`。面板（`config/ConfigPanel`，UIStrings 键
`${modID}:ModConfig`：`TEXT[0]` 是固定的重启行、其余 7 项是开关标签，tooltip 在 `EXTRA_TEXT`）的开关状态取
**磁盘现值** `Config.stored(key)`——打开面板看到的就是重启后会读到的值，而不是快照；`onCreate` 另有重入守卫
（`built` 字段）：BaseMod 的 `ModBadge.receivePreUpdate` 每次点徽章都调 `ModPanel.onCreate`，而 `ModPanel.onCreate`
只用 `created` 守住自己的 create 回调，不守子类加的控件。

**派生开关**：`Config.content()` = `cards() || relics()`，不是独立键。奇巧、小刀四件套、印记、残虐天性、洗牌触发
与卡牌和遗物两端都绑定（卡牌给出机制，遗物发放小刀、触发洗牌），所以勾选任一总开关即自动开启，两项都关才关；
商店与心脏层的遗物生成仍只看 `relics()` / `actFourBlock()`。归属只有三种口径：纯卡牌入口（替换表、卡图与图标
加载、稀有度、完美打击、噬咬、灼伤、疾风连击、四个计数补丁）挂 `cards()`；纯遗物规则（替换表、商店与品级池、
`RelicChecks`、各遗物类内钩子、勺子的存档字段）挂 `relics()`；`content()` 只含上面那五个机制与洗牌触发。权威
名单是 `scripts/verify.ps1` 的 `$gated` 分组，文档里不另抄一份。

**涅奥遗物**（`relics/neow/`）：21 件（17 正面 + 4 负面）。`NeowRelicCatalog` 的 `localId → Supplier` 工厂表是
id、图标路径（`images/relics/neow/<localId>.png`，128×128，缺图回退同目录的 `placeholder.png`）与文案键的唯一来源；
`registerAll()` 在 `receivePostInitialize` 里**无条件**注册——先开后关的存档读档时要按 id 找到原型，跳过注册会拿到
`null`，代价是图鉴 SPECIAL 区留着 21 件此刻拿不到的遗物。`AbstractNeowRelic.onEquip()` 是 `final` 且只转发
`apply()` 并吞掉 `RuntimeException`：调用链是
`NeowEvent.update → buttonEffect → spawnRelicAndObtain → obtain → onEquip`，异常逃出去 `NeowEvent.waitingToSave`
就永远不置位。`NeowRelicGrant` 把「构建」与「发放」分成两步——先建好整项的所有遗物再 `spawn`，中途失败不会出现
「代价已发、收益交还原版」的双扣；百分比也在这里取整一次（`hpBonus = (int)(maxHealth * 0.1F)`，`+20%` 是它的两倍，
`PERCENT_DAMAGE` 为 `currentHealth / 10 * 3`）。要发原版遗物只能排 `AbstractDungeon.overlayMenu.relicQueue`：
`onEquip` 正跑在 `OverlayMenu` 遍历 `player.relics` 的循环里，当场加会抛 `ConcurrentModificationException`。

**`patches/NeowRewardPatch`**：原版 `NeowReward.activate()` 没有可用的钩子（选项就地结算），所以整段前缀接管：
`Config.neow()` → 每日挑战/试炼 → `covers(type, drawback)` 三道门，任一 miss 都 `SpireReturn.Continue()`
（替换半项比不替换更糟）；`VANILLA_TYPES` 放行涅奥的哀叹与 Boss 遗物交换；接管后必须补写原版方法末尾的
`metricData.addNeowData`。

**开屏**：`effects.ChooseDeckCardsEffect` 有 8 个 `Choice`：`REMOVE_EXHAUST`、`ADD_TO_DECK`、`ADD_ANY_COLOR`
（勺子、星系仪、星盘用「任意张数」网格）与 `REMOVE_ONE`、`REMOVE_TWO`、`UPGRADE_ONE`、`TRANSFORM_ONE`、
`TRANSFORM_TWO`（原版涅奥的删牌/升级/变化网格，固定张数）。`start(...)` 延迟 `OPEN_DELAY = 0.4F` 秒再开屏，
`openNow(...)` 在调用它的那一帧就开屏并直接返回是否开成——涅奥选项必须走后者：事件在选项结算后立刻显示「继续」
按钮，延后的网格会落到地图后面。两者开的不是同一个重载：`openNow` 用 7 参
`gridSelectScreen.open(group, numCards, tipMsg, forUpgrade, forTransform, canCancel, forPurge)`——`forUpgrade`
只在 `UPGRADE_ONE` 为真、`forTransform` 只在 `TRANSFORM_ONE`、`canCancel` 恒 `false`、`forPurge` 只在
`REMOVE_ONE`（原版自己就有"删 1 走净化样式、删 2 不走"的不一致，照抄不修正）；`start` 那条老入口仍用 4 参
`open(group, numCards, true, message)`，它会把 `anyNumber` 置真，只服务星盘/星系仪/勺子的"任意张"，不能拿来开
固定张数。

### 其它机制实现

- **无色选牌加「跳过」**：`ColorlessSkipPatch` 给 `CardRewardScreen.customCombatOpen` 打开跳过硬开关，
  覆盖发现、无色药水、工具箱、尼尔里的典籍、外来影响；普通卡牌奖励与观者的「抉择」不受影响。
- **移除数值上限**：原版把格挡/力量·敏捷·集中·枷锁/中毒(9999)/充能/能量钳制在 ±999，现放宽到 int 上限。
  补丁为 `NoBlockCapPatch`、`NoPowerCapPatch`、`NoEnergyCapPatch`：**Prefix 算原值、仅当钳制真的触发时由
  Postfix 写回**，不复制也不替换原版代码，其它模组的补丁照常运行。
- **溢出饱和**：上限解除后，越界运算饱和到 int 上限而不是翻符号（"超过上限就是上限"）。由
  `util.SaturatingMath` 与 `NoPowerCapPatch`/`NoBlockCapPatch`/`NoEnergyCapPatch`/`TriplePoisonSaturatePatch`
  负责；重刃不再沿用原版"乘上去再除回来"的取巧写法。
- **洗牌事件**：`EmptyDeckShuffleAction` 结算完成时标记"待处理"；`ShuffleAllAction`（重启）只搬弃牌堆，还要等它
  在第一次 `update` 里用 `addToTop` 排入的 `PutOnDeckAction` 把手牌搬进抽牌堆、以及重启随后排的 `ShuffleAction`
  真正洗牌，才标记完成（`waitingForHandOnDeck` → `waitingForFinalShuffle` → `pendingShuffle`）。之后等
  `SoulGroup.isActive()` 为 false（洗牌动画播完）且没有界面打开时才触发。堆栈、结茧、羽化、套娃都依赖它。
  普通 `ShuffleAction`（深呼吸）不接，避免同一次洗牌触发两次；`ShuffleAction` 只在上面的尾段流程里被认。
- **界面保护（只改时机，不取消效果）**：浏览牌堆/地图/单卡界面期间，洗牌触发、医药箱·蓝蜡烛的抽牌处理、
  勺子·星系仪选牌都推迟到界面关闭后执行。
- **选牌界面清理**：共享的 `GridCardSelectScreen.selectedCards` 由两个钩子看住。`ChooseDeckCardsEffect$SettleOnClose`
  给 `AbstractDungeon.closeCurrentScreen()` 加前缀：网格关闭**之前**就结算并清空选牌，覆盖层的取消/离开按钮、
  设置退出、重启 mod 都不会把这份选牌留给下一帧的房间更新（商店 `updatePurge()` 会把它当删牌服务）。
  `patches.AbandonedPickPatch` 在 `AbstractDungeon.reset()`（退出本局时执行，含「保存并退出」）后置清空该列表并
  `ChooseDeckCardsEffect.forget()`，兜住不经过 `closeCurrentScreen` 的整局清理。选牌打开时还会隐藏覆盖层取消按钮，
  并且不会开在已打开的网格/设置/手牌选牌界面之上（`busyScreen()`）。
- **商店遗物降价**：`ShopPricePatch` 在 `StoreRelic` 构造完成后按遗物自身品级改写价格——罕见 −50、稀有 −100
  （原版 250 / 300 → 200 / 200）。只动商店货架，不影响宝箱与奖励。
- **灼伤·虚无**：`cards/status/Burn` 本身不改，保持原版（无虚无、回合结束受伤后进弃牌堆）。被 `util.EtherealMark`
  加上虚无后，回合结束仍走原版自动打出（`Burn.triggerOnEndOfTurnForPlayingCard` 入队 → `use()` 结算伤害），
  只是 `patches.BurnEtherealPatch$ExhaustInsteadOfDiscard` 在 `UseCardAction` 构造器后缀里把这张牌标成消耗，
  于是这次打出把它送进消耗堆而不是弃牌堆。不要在 `triggerOnEndOfPlayerTurn` 上补伤害：自动打出发生在
  `callEndOfTurnActions`，早于 `DiscardAtEndOfTurnAction`，那时牌已不在手牌，钩子不会执行。
- **欧米伽奖励**：`rewards.OmegaRemovalReward` 拾起后打开与商店相同的删牌网格，打开时调用
  `AbstractDungeon.dynamicBanner.hide()`——奖励界面的随机横幅（「好好搜刮！」等）原版会画在网格之上；
  取消或确认后奖励界面 `reopen()` 会重新显示横幅。

### 主类与辅助类

工程按运行职责组织：

| 目录 | 职责 |
|---|---|
| `src/main/java/anotherspirerework/cards/<color>/` | 按颜色组织的卡牌实现 |
| `src/main/java/anotherspirerework/relics/` | 每件重做遗物的实现与所属补丁 |
| `src/main/java/anotherspirerework/patches/` | 原版方法补丁、替换注册和注入字段 |
| `src/main/java/anotherspirerework/config/` | 模组自身开关（`Config`）与 Mods 列表里的 Config 面板（`ConfigPanel`） |
| `src/main/java/anotherspirerework/actions/` / `effects/` | 战斗动作 / 跨房间或界面效果 |
| `src/main/java/anotherspirerework/powers/` | 能力及洗牌监听接口 |
| `src/main/java/anotherspirerework/util/` | 可复用的本地化、标记、存档和计算助手 |
| `src/main/resources/` | 模组元数据、本地化与图片 |
| `src/test/java/` | 无图形环境回归检查 |
| `scripts/` | 仓库内静态验证；构建入口仍在仓库外部 |
| `target/` | 仓库刻意跟踪的编译与交付产物，不作为清理目录 |

主类 `AnotherSpireRework`（`@SpireInitializer`）负责订阅、生命周期分发、元数据和对外资源查询。
`receiveStartGame` 与 `receivePostBattle` 共用 `resetCombatState()` 清理战斗标记；小屋子的重置仍只在开局执行。
`util.Localization` 负责字符串与关键词加载，共用英语兜底后覆盖当前语言的流程；保留 BaseMod 命名空间注册和
`GameDictionary` 普通词注册，以支持原版卡牌文本中的关键词提示。

主类提供的查询助手：

| 方法 | 用途 |
|---|---|
| `makeID(String)` | 生成 `modID:name`，本地化 lookup key |
| `getCardStrings(String)` / `getPowerStrings(String)` | 读带命名空间的字符串；缺失时记录 error 并回退 mock |
| `extendedDescription(CardStrings, int)` | 安全读 `EXTENDED_DESCRIPTION[i]`，越界或翻译缺失返回空串 |
| `localizationPath(String lang, String file)` / `imagePath(String file)` | 资源路径拼接 |
| `inCombat()` | 当前是否在战斗中 |

订阅的 BaseMod 钩子：`PostInitialize`、`PostBattle`、`PostDraw`、`PostExhaust`、`PostDungeonUpdate`、
`PostPowerApply`、`StartGame`、`PreStartGame`、`EditStrings`、`EditKeywords`。

洗牌事件 `patches.ShuffleTriggerPatch`：

| 方法 | 用途 |
|---|---|
| `fire()` | 先把抽牌堆里的堆栈移到顶部，再触发所有 `DrawPileShuffleListener` 与套娃 |
| `reset()` | 战斗开始/结束时清空待处理标记与「等待洗手牌／等待收尾洗牌」标记 |
| `tick()` | 每帧兜底（由 `receivePostDungeonUpdate` 调用），处理"抽牌先结束、动画还没播完"的路径 |
| `flush(AbstractGameAction)` | 包级；三步洗牌流程结束、动画结束且无界面时触发，并把被中断抽牌的剩余张数放回队首 |

选牌界面 `effects.ChooseDeckCardsEffect`：`start(Choice, String message, int maxCards)`、`openNow(Choice, String message, int maxCards)`、
`browsingCards()`、`busyScreen()`、`settle()`、`exhaustChoices()`、`forget()`、
`enum Choice { REMOVE_EXHAUST, ADD_TO_DECK, ADD_ANY_COLOR, REMOVE_ONE, REMOVE_TWO, UPGRADE_ONE, TRANSFORM_ONE, TRANSFORM_TWO }`。
它挂在 `AbstractDungeon.effectList` 而**不是**战斗 Action：`GameActionManager.addToBottom` 只在战斗房间接收动作，
商店/宝箱拾取时会被直接丢弃。选牌一关闭就由 `SettleOnClose`（`AbstractDungeon.closeCurrentScreen` 前缀）结算并清空
共享的 `selectedCards`，不把这份选牌留给下一帧的 `ShopRoom.updatePurge()`/`ShopScreen.updatePurge()`；`busyScreen()`
让它不覆盖已打开的网格/设置/手牌选牌界面，打开时还会隐藏覆盖层取消按钮。勺子分支只列带消耗的牌，且列出的
是永久牌组里的原对象而不是副本。

饱和算术 `util.SaturatingMath`：`fromLong(long)`、`add(int,int)`、`subtract(int,int)`、`multiply(int,int)`。

卡图 `patches.CardArtLoaderPatch`：`candidateNames(String cardID, String assetUrl)` 按"卡 ID 去空格 → 图片路径转下划线
→ 图片文件名"返回候选名。

能力图标 `patches.PowerArtLoaderPatch`：`fileId(String powerId)`（去掉 `anotherspirerework:` 前缀）、
`candidateNames(String powerId, String className)`、`owns(String className)`（只认 `anotherspirerework.powers.*`）、
`load(String name, int size)`：按 `<名字>_48` / `_128` 找图；48 缺失时由 128 经 `scaledDown48` 缩放生成。

供其它补丁复用的静态助手：

| 类 | 方法 |
|---|---|
| `ExhaustTracker` | `onCardExhausted()`、`exhaustedThisTurn()`、`reset()`（燃愿判断本回合是否消耗过牌） |
| `util.RelicChecks` | `owned(id)`、`inActFour()`、`ignoreHasRelic(id)`（生成 `ExprEditor` 关掉指定遗物的原版 `hasRelic` 分支）、`loseEnergy()`、`isCjk(language)`、`keywordSuffix(language)`、`withoutExhaustText(desc, keyword)`、`serpentTurnActive(turn)`、`blackStarActive(kills)`、`sozuLocked(combat, sozu, discarded)` |
| `util.SlyMark` / `patches.SlyPatch` | `keywordLine()`、`isSly(card)`、`mark(card)`、`apply(card)`、`ensure(card)`：奇巧标记与第一行关键词；`SlyPatch$Discard` 在手动丢弃后排队 `SlyPlayAction`（`SlyPlayAction.interrupted()` 为真时不排队），`SlyPatch$EndTurn` 在结束回合时调用 `SlyPlayAction.interrupt()` 移除队列里尚未开始的奇巧，`SlyPatch$NewTurn` 在下一回合 `enable()` 时 `resume()`，`SlyPatch$Description` 在文本重建时补关键词行 |
| `actions.SlyHistoryAction` | `wrapNewActions(card, before)`：仅适配奇巧新生成的终结技、超光速、碎击、重做圣洁的历史依赖动作；`update()` 临时提供含源牌的历史副本，`finally` 恢复真实列表，不增加实际出牌次数 |
| `util.RelicSave` | `formatCounts(Map)`、`parseCounts(String)`：勺子「去消耗」的存档格式（纯逻辑，便于无图形环境测试） |
| `patches.SpoonFieldPatch` | `REMOVED`：勺子「已去掉消耗」的每张牌标记（`SpireField<Boolean>` 注入 `AbstractCard`），升级/预览重建文本时据此重新去掉消耗关键词 |
| `patches.RelicSwapPatch` | `replacements()`：45 件遗物的替换表；在 `RelicLibrary.initialize()` 后替换原型/品级列表/颜色列表并带过 `isSeen` |
| `patches.RelicTierPatch` | `poolFor(id)`、`normalizePools(...)`、`normalizeRelicPools()`：旧存档里棱镜碎片/小屋子的池位置修复 |
| `patches.ActFourRelicBlockPatch` | `BLOCKED`（27 件清单）、`blocked(id)`：第四幕屏蔽；自己声明 `canSpawn` 的 21 件逐个前缀 |
| `patches.ShopRelicPatch` | `sellable(id)`：商店只卖自身品级为 SHOP 且 `canSpawn()` 的遗物；池抽取把 `KeepInPool` 与条件遗物留在池里 |
| `relics.*` | 每件遗物的行为都在自己的类里；`relics.KeepInPool.keepInPool()` 表示"暂时不满足、留在池里" |
| `ShopPricePatch` | `discounted(RelicTier, int)`：商店折后价；常量 `UNCOMMON_DISCOUNT = 50`、`RARE_DISCOUNT = 100` |
| `RagnarokXAction` | `energyFor(int)`：X 费的当前取值（含化学物 X），卡面显示与结算共用 |
| `SadisticNaturePower` | `active()`：玩家是否持有残虐天性，供两处伤害补丁判定 |
| `BlurDrawPower` | `onCardDrawn(AbstractCard)`：残影的抽牌结算，由主类 `receivePostDraw` 调用 |
| `relics.MedicalKit` / `relics.BlueCandle` | `onCardDrawn(AbstractCard)`、`processPendingDraws()`：抽到状态/诅咒的延迟处理，由主类 `receivePostDraw` / `receivePostDungeonUpdate` 调用 |
| `relics.StrangeSpoon` | `mark`、`strip`、`removed`、`hasExhaust`、`onSave`/`onLoad`、`restorePending()`：去消耗的拾取/复制/存档恢复；`onLoad` 在战斗准备前就恢复；`$Description` 在每次重建文本时按标记补删消耗关键词；`SaveData` 是注册的存档字段 |
| `relics.Matryoshka` | `drawOnShuffle()`：洗牌事件触发，由 `ShuffleTriggerPatch.fire()` 调用 |
| `relics.BlackBlood` | `reset()`：战斗开始/结束时清空"本次已触发"标记 |
| `relics.BlackStar` | `onVictory(room)`、`resetRun()`、`sync(relic)`、`currentElites()`、`vanillaElites()`；`SaveData` 是注册的存档字段 |
| `relics.PrismaticShard` | `StatMigration`：旧存档一次性补基础能量/抽牌量 |
| `relics.SneckoEye` | `Migration`：旧存档补第 3 个手牌位 |
| `relics.TinyHouse` | `tick()`、`reset()`：自由营火；常量 `REOPEN_DELAY = 0.3F`、`FORCE_AFTER = 3.0F` |
| `relics.Cauldron` | `isBrewing()`：大锅打开自己的奖励界面期间，破碎王冠不转换卡牌奖励 |
| `relics.HandDrill` | `bypass(DamageInfo)`：手钻无视格挡/坚不可摧 |
| `patches.ShivDescriptionPatch` | `refresh(AbstractCard)`、`refreshAll()`、`variant(boolean, boolean)`：乾坤一掷/死吧死吧死吧生效时的小刀卡面文案 |

新 Power（19）：`NextTurnFocus`、`GlassKnifeMark`、`Mark`、`HelloWorldAnyCard`、`ShivMastery`、`FreeSkill`、
`CreativeAIUpgraded`、`BattleHymnSmite`、`LikeWaterCalm`、`StudyInsight`、`DevotionDraw`、`ScuffleDraw`、
`ShuffleEnergy`、`ShuffleSeek`、`ShivAllEnemies`、`ShivPoison`、`BlurDraw`、`SadisticNature`、`SlyTools`； `WaveOfTheHandStancePower`，继承原版 `WaveOfTheHandPower` 并沿用其原版 ID。

新 Action（21）：`WhirlwindXAction`、`MultiCastXAction`、`GashClawAction`、`DiscardForShivsAction`、
`PlayShivsFromExhaustAction`（含 `reset()`）、`ExhaustAllStatusAction`、`ExhaustAllHandAction`、`IncreaseCostAction`、
`SanctityEnergyAction`、`ShivDamageAction`、`ShivDamageAllAction`、`BouncingFlaskXAction`、`RagnarokXAction`、
`ReturnCardToHandAction`、`PercentJudgementAction`、`ReachHeavenAction`、`PlayRandomAttackFromDrawPileAction`、
`SlyPlayAction`、`AddEtherealToHandAction`、`SetupSlyAction`、`TypeFromDeckToHandAction`。

Power 一律用 `anotherspirerework:` 命名空间 ID，图标复用原版区域，不需要额外美术；
`Entrench` 刻意复用原版 `NextTurnBlockPower`。

观察者接口 `powers.DrawPileShuffleListener`：实现 `onDrawPileShuffled()` 的 power 自动接入洗牌事件
（结茧、羽化即通过它工作）。

### 存档

`BaseMod.addSaveField` 注册了四个自定义字段：

| 字段 | 内容 |
|---|---|
| `EliteKills` | `relics.BlackStar.SaveData`：黑星的全局精英击杀数；旧存档以原版前三幕击杀数兜底 |
| `TurnRelicStatsV1` | `relics.PrismaticShard.StatMigration`：一次性迁移，给已持有的棱镜碎片补基础能量/抽牌量，迁完打标记不再重复 |
| `SpoonNoExhaust` | `relics.StrangeSpoon.SaveData`：勺子"已去掉消耗"的牌，按"卡牌 ID + 升级次数 + misc"记张数；`onLoad` 读完立即按张数重新应用（早于战斗牌组复制），`receivePostDungeonUpdate` 仅兜底 |
| `SneckoHandV1` | `relics.SneckoEye.Migration`：给旧存档的异蛇之眼补上第 3 个手牌位 |

字段键（`makeID(...)`）与数据格式都没变，旧存档可继续读。

另有一项**不走自定义字段**的存档兼容处理：遗物池（`shop_relics` / `boss_relics`）随存档保存，读档时不会按品级重建，
因此在品级改动之前开局的存档会把棱镜碎片留在商店池（实例已是 BOSS 品级，`getPrice()` 返回 999 金币）、
把小屋子留在 BOSS 池。`RelicTierPatch.normalizePools`（`AbstractDungeon.loadSave` 的后缀补丁）读档后把
这两件挪回各自品级的池子，插入位置由该局种子决定（存档/读档不会重置遗物池），已持有的遗物丢弃不放回；
`ShopRelicPatch` 另有品级守卫，商店位置只接受自身品级为商店遗物的 id。新开局本来就按品级建池，不受影响。

原则：**不猜测存档没有保存的信息**（例如旧长蛇戒指是原版还是重写版，存档只有 ID）；
不承诺"先升级、再退回旧版本、再升级"的混用存档。

### 构建与验证

```powershell
# 必须用 JDK 8；默认的 JDK 25 会让 PatchContractTest 在 javassist 里抛 NPE
$env:JAVA_HOME='<JDK 8 安装目录>'; mvn -B clean package
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/verify.ps1 -CheckJar
```

- 产出 Java 8 字节码（`maven.compiler.source/target = 1.8`），输出 `target/anotherspire.jar`
  （artifactId 为 `anotherspire`；旧文档里的 `anotherspirerework.jar` 已废弃）。
- **默认不部署**：`mod.deploy.skip` 默认 `true`，而且 Ant 的 `unless` 判定的是"属性有没有被设置"，
  传 `-Dmod.deploy.skip=false` 同样会**跳过**复制。要部署就手动把 jar 拷贝到游戏 `mods/`，
  再用 Java 8 启动 ModTheSpire，只启用 BaseMod + 本模组。
- 代码改动必须重新构建并重启游戏才生效。
- 依赖不在默认 Steam 目录时，用 `mvn -f pom.xml '-Dlocal.dependencies=<目录>' clean package`。

| 层级 | 入口 | 能证明什么 |
|---|---|---|
| 纯逻辑回归 | `SaturatingMathTest` | 饱和算术与随机边界，不初始化图形环境 |
| 补丁契约 | `PatchContractTest`（随 `mvn package` 运行） | 用真实依赖 JAR 校验目标方法、locator、字段与 Instrument 后的字节码 |
| 资源与打包 | `scripts/verify.ps1 -CheckJar` | JSON、双语键与 `!D!`/`[E]` 词元、147 张唯一卡牌替换、45 件唯一遗物替换、21 件涅奥遗物、8 组开关的 52 个门控文件、卡图尺寸、JAR 条目 |
| 真实运行 | ModTheSpire + 游戏内场景 | 补丁组合、动作/UI 时序、卡面观感、存档迁移；**前三层都不能替代它** |

### 改代码的硬性规则

1. **有返回值的 `@SpirePostfixPatch`，第一个参数必须是 `__result`。** MTS 按位置传参（返回值在前、实例在后），
   写成 `(__instance, __result)` 会把源对象当副本返回——曾经导致"战斗中消耗一张牌，永久牌组里也消失、
   下局只剩发光底盘"。
2. **每个 `AbstractPower` 子类必须声明 `powerStrings` 字段**：能力列表按该字段名反射取标题，
   缺了就取不到本地化文本。
3. **新增/修改卡牌必须同步双语**：`localization/eng|zhs/CardStrings.json` 用 `anotherspirerework:<原版ID>` 键；
   中英键集合必须一一对应，`!D!`/`!M!`/`[E]` 等词元序列必须完全一致（大小写敏感）。遗物同理走 `RelicStrings.json`。
4. **替换表必须仍是 147 个唯一卡牌实例**（`CardSwapPatch.replacements()`）与 **45 个唯一遗物实例**
   （`RelicSwapPatch.replacements()`）；增删后同步更新 `verify.ps1` 的断言和本文数量。
5. **卡图只能是 250×190 或 500×380**，文件名用卡 ID 去空格或原版图片名；能力图标放 `images/powers/`，
   只给 128×128（`_128`）会自动生成 48×48，也可两档都放；拼错目录/文件名会被 `verify.ps1` 警告。
   完整可替换清单见根目录 `ART_ASSETS.md`。
6. **遗物与卡牌同一范式：一件遗物一个类。** 在 `relics/<名称>.java` 继承原版遗物类，只覆写要改的钩子；
   **未覆写的原版钩子就是继承的**，所以不要再写包装类。原版类自己覆写 `updateDescription()` 的遗物，
   子类必须一并覆写，否则读档时会被原版文案覆盖。
7. **条件生成遗物**不满足条件时要留在池中，不能消耗掉本局的一次生成机会（`relics.KeepInPool` / `canSpawn()`）。
8. **补丁优先 Prefix/Postfix/语义 Locator**，`Replace`/`Insert` 只在上面的手段都不行时用；
   需要绕过原版 `hasRelic` 之类判断时走 `util.RelicChecks.ignoreHasRelic`。
9. **中文本地化的 ` NL ` 空格、`#`/`*` 标注与关键词边界不要机械删除**；JSON 能解析不等于卡面渲染正确。
10. **新内容用命名空间 ID**；刻意替换原版内容可以保留原版 ID，但要在文档说明冲突范围。
11. 新增延迟工作（需要等动画/界面结束的）沿用现有落点：每帧工作放 `receivePostDungeonUpdate`，
    战斗开始/结束的状态清理放 `receiveStartGame` / `receivePostBattle`。
12. **「消耗」标志必须与中英文本一致**：带消耗的牌两种语言都要写「消耗 / Exhaust」，
    不消耗的牌一处都不能出现（`verify.ps1` 都有断言）。带 `UPGRADE_DESCRIPTION` 的卡在 `upgrade()` 里要显式
    `rawDescription = cardStrings.UPGRADE_DESCRIPTION; initializeDescription();`——引擎不会自动应用它。
13. **运行时往卡面加关键词（虚无、奇巧）不要只写一次 `rawDescription`**：卡面文本会被重建（查看牌堆／牌组、
    战斗中新造的副本、升级等），写一次就会丢。虚无走幂等的 `util.EtherealMark`，奇巧走 `util.SlyMark`，并在
    `AbstractCard.initializeDescription` 前缀里补齐（`relics.FrozenEye$Description`、`patches.SlyPatch$Description`）；给牌组里的牌只加文本、
    不置标记，战斗结束再还原（`FrozenEye.onVictory`）。
14. **凡挂在重做内容上的钩子都要门控，并进 `verify.ps1` 的白名单**：白名单按 8 组开关（`cards`、`relics`、`neow`、
    `bugFixes`、`caps`、`shopPrice`、`actFourBlock`、`content`）维护 52 个文件，名单里的文件必须出现
    `Config.<key>()`；主类 `AnotherSpireRework.java` 单列在多键表 `$gatedMany` 里（`relics`、`cards`、`content`
    三个键都要有）。新增遗物的钩子时把它的文件加进 `relics` 组，新增就地改写的卡牌补丁加进 `cards` 组，否则门禁
    失败。不进白名单只代表门禁不检查，漏了门控的钩子会在玩家关掉开关后继续作用于原版对象
    （`PatchContractTest.switchGatingRegression()` 校验编译后的调用）。
15. **`@SpireInstrumentPatch`（字节码改写）与 `@SpireEnum` / `SpireField` 在装载期就固定，运行期关不掉**：
    给这类入口加开关，要么把判断写进被改写的表达式（`Config.x() && $proceed(...)`），要么让被调用的本模组助手
    在关闭时返回原版答案（`util.RelicChecks.ignoreHasRelic` 等）；`SpirePatch.CLASS` 的字段与 `@SpireEnum` 常量
    无法条件化，只能常开（`SlyFieldPatch`、`SpoonFieldPatch`、`OmegaRewardTypePatch`）。

### 已知取舍

- 浏览牌堆、地图或单卡界面期间，洗牌触发、医药箱·蓝蜡烛的抽牌处理、勺子·星系仪选牌都**推迟到界面关闭后**；
  被推迟的牌若在此之前已离开手牌（例如被打出），本次处理会跳过。效果本身不取消。
- 勺子的"继承去消耗"按源卡牌对象判定，读档在自定义字段 `onLoad` 里、战斗准备之前按"ID + 升级 + misc 张数"恢复，
  这样战斗牌组复制时才能继承；战斗牌组复制、多利之镜等**等价复制**会一并继承。
- 数值上限放宽只到 int 上限：这些值存在 `int` 字段里（`AbstractCreature.currentBlock`、`AbstractPower.amount`、
  `EnergyPanel.totalCount`），改成 `long` 意味着替换字段、所有读取公式和存档格式。
- **小屋子的自由营火**：每个营火选项用它自己的原版结算，本模组只做两件事——把刚用过的选项置灰
  （每个选项每次营火各一次），以及在该选项的**特效与界面都结束之后**用 `CampfireUI.reopen()` 把营火放回去，
  并把房间标记为完成。等待在 `receivePostDungeonUpdate` 里做，另有 `FORCE_AFTER = 3.0F` 的兜底。
  在锻造/抽烟/净化的选牌界面点取消会**退还**该选项（点选项时置灰的「回忆」也一并恢复；此前已经用掉其它选项则仍锁定）。已知小瑕疵：休息、举重、挖掘、回忆会淡出营火的循环环境音，
  放回营火后本处营火是安静的。
- **疾风连击**从消耗堆/抽牌堆回手用的是本模组自己的 `ReturnCardToHandAction`；手牌已满
  （`BaseMod.MAX_HAND_SIZE`）时它留在原处，不会掉进弃牌堆。
- **瓶装三遗物**的幕数门槛在**遗物池抽取时**生效：抽到但未到第三幕时 `KeepInPool` 让它们留在可存档的池里；
  其余条件仍按原版处理。
- **遗物文案**：读档时原版会对每个遗物调用 `updateDescription(PlayerClass)`；只有原版类自己覆写了该方法的
  五件遗物需要在子类里一并覆写，其余遗物的文案在构造函数里由 `getUpdatedDescription()` 设好即可。
- **同方法的同类型补丁顺序**：祈祷轮与恩洛斯的礼物现在是两个独立的 `setupItemReward` 后缀，
  精英房里两组额外奖励的排列顺序不保证（只影响显示顺序，不影响奖励内容）。
- **N'loth 事件**直接 `new NlothsGift()`，不走遗物库；由 `relics.NlothsGift` 内的嵌套仪器补丁换成重写类，
  这是原版唯一一处绕过 `RelicLibrary.getRelic` 的遗物构造。
- **残虐天性**的翻倍只作用于敌人的**普通伤害**；敌人身上的虚弱/易伤层数本身不变，改的是它们生效的比例。
  该 power 的 `amount` 固定为 `-1`，buff 图标不画数字；多张仍只留一个图标，`active()` 只看 ID。
- **涅奥开关关掉后 21 件遗物仍注册**：`Config.neow()` 只决定是否接管 `NeowReward.activate`，遗物照常进
  `RelicLibrary`；跳过注册会让「先开后关」的存档读档时按 id 取到 `null`，代价是图鉴 SPECIAL 区留着这 21 件。
  另：涅奥的网格开着时崩溃/强退/换房间，遗物已进遗物栏但效果没结算，`AbandonedPickPatch` 只清状态、不会重开屏，
  接受这一损失（开局一次性内容，重开一局成本极低）。
- **接管后原版 `NeowReward.activated` 永远不置 true**：`NeowRewardPatch` 整段接管 `activate()`，`NeowEvent` 也从不
  读这个字段，所以 `NeowReward.update()` 的网格分支不会二次结算——这是**对的**，不要"顺手修好"它：把它置 true 会让
  已经结算过的选项再结算一次（正面双发、负面双扣）。
- **「三选一」涅奥遗物没有绑定 option 时只闪一下**：`neow_pos_choice`、`neow_pos_choice_rare`、
  `neow_pos_choice_colorless`、`neow_pos_choice_colorless_rare` 四件靠 `NeowRelicGrant.RewardAware` 拿到持有原版随机
  逻辑的 `NeowReward`；读档时 `makeCopy` 出来的原型副本没有它，`apply()` 见 `reward == null` 就 `flash()` 返回，
  不再抛 NPE（`onEquip` 会吞掉异常，所以原来只是静默无效）。这类副本本身不会被发放，正常开局不受影响。

#### 开关关不掉的部分（如实清单）

关掉开关**不等于**这些痕迹消失。下面按现状记账；它们不是待修的 bug，改之前先对照 `AGENTS.md` 的门控硬规则。

- **装载期注入的常量与字段**：`@SpireEnum`（`OmegaRewardTypePatch`）与两处 `SpirePatch.CLASS` 字段
  （`SlyFieldPatch`、`SpoonFieldPatch`）由 MTS 在装载时写进原版类，运行期撤不掉；它们没有外部表现，但"读这两个
  布尔字段先判内容"（`SlyMark.isSly`、`SpoonFieldPatch.REMOVED`）这条约定要一直维持。补丁本身也是装载期施加的：
  关开关是让被施加的代码走原版分支，不是卸载补丁。
- **四个存档字段照注册、照写盘**：`BaseMod.addSaveField` 的 `EliteKills`、`TurnRelicStatsV1`、`SpoonNoExhaust`、
  `SneckoHandV1` 无条件注册，`onSave` 也不判开关，只有 `onLoad` 在关掉后不再应用。"关 = 原版"只对本模组自己的
  代码成立：别的模组（包括将来与 compact-lib 并存时它的前缀）不在此保证内。
- **`AbandonedPickPatch` 故意常开**：它是选牌基建的整局兜底（`AbstractDungeon.reset` 之后清空共享
  `selectedCards` 并 `forget()`），不归「原版 bug 修复」开关——那一项实际只控 4 个补丁
  （`RetainedCardFadeInPatch`、`SmoothReturnToHandPatch`、`ColorlessSkipPatch`、`IndignationStancePatch`）。
- **空转钩子还在跑**：`PlayShivsFromExhaustAction$ContinueReplay`（`continuations` 表只由本模组 action 填）、
  `ChooseDeckCardsEffect$SettleOnClose`（`showing == null` 直接返回）、`StrangeSpoon$Description` / `$Copies`
  （按 `REMOVED` 标记 / `removed()` 结构比较，正常局里没有标记的牌就什么都不做）、`BustedCrown$PostCombatSave`（`roll != null && roll.shown()` 才回卷，`roll` 只由被
  门控的 `CrownRewards` 设置）、`ShuffleTriggerPatch` 的 `Empty` / `All` / `HandOnDeck` / `FinalShuffle`（只置包内
  flag，真正触发在 `flush()` 里判 `content()`）、`SlyPatch$EndTurn` / `$NewTurn`（置/清 `SlyPlayAction` 的中断
  标记，队列空时无意义）、`NoBlockCapPatch` 的 `Prefix` / `Insert` 与 `NoPowerCapPatch` 的各 `Prefix`（只把原值记进
  静态字段，写回全在判 `caps()` 的 `Postfix` / `restore()` 里）。没有外部行为，但每个相关事件里都还在执行。
- **文件级白名单只证明"提到了开关"**：`scripts/verify.ps1` 的 `$gated` 只断言这些文件里出现过
  `Config.<key>()`，不证明每一处该门控的地方都门控了——同一文件里删掉其中一处，脚本仍然绿。
  `PatchContractTest` 的 `requireCalls` 会核对编译后的调用，但只覆盖它列出来的那些方法。真正的兜底是
  `AGENTS.md` 那条硬规则（挂在重做内容上的钩子都要门控并进白名单）。
- **传递式门控的类不算漏加**：`BlackBlood` 的伤害钩子靠 `relic instanceof anotherspirerework.relics.BlackBlood`
  生效（遗物不替换时恒假）；四个 X 费 action（`WhirlwindXAction`、`MultiCastXAction`、`BouncingFlaskXAction`、
  `RagnarokXAction`）里的 `hasRelic("Chemical X")` 是原版逻辑，而这些 action 只有模组卡牌才会构造。它们自身没有
  `Config`、也不在白名单里，不要"顺手补门控"。
- **套娃的抽牌跟着洗牌触发走**：`Matryoshka.drawOnShuffle` 自己也不判开关，上游是 `ShuffleTriggerPatch.flush()`
  的 `content()`（= `cards() || relics()`），所以只有两个总开关都关才停；只关遗物、留着卡牌时，原版套娃的开箱
  遗物与本模组的"洗牌抽一张"会同时存在。这是 `content()` 双开关口径的直接后果，要让套娃单独判 `relics()`
  就得先改洗牌触发的分工。
