"""问题分层：先判断该不该答、该谁答，再决定要不要检索、要不要调模型。

参考黔行智导（D:\\竞赛）AiService.classifyQuestion 的三档思路，按学习平台扩展为：

    safety      安全红线（自伤 / 违法 / 色情）        固定话术，不检索
    identity    问助手身份                            固定话术，不检索
    capability  问助手能力                            固定话术，不检索
    usage       问怎么用                              固定话术，不检索
    greeting    问候                                  固定话术，不检索
    thanks      感谢                                  固定话术，不检索
    bye         告别                                  固定话术，不检索
    offtopic    域外（股票 / 医疗 / 法律 / 代写作业）  固定话术，不检索
    general     域内通用（考研 / 求职 / 学习方法）    先检索，空则按通用建议答并标注
    domain      课程域内                              正常 RAG，空则澄清

纯标准库、纯函数，方便单测；所有文案集中在本文件，改文案不用动逻辑。
"""
import re

SAFETY = "safety"
IDENTITY = "identity"
CAPABILITY = "capability"
USAGE = "usage"
GREETING = "greeting"
THANKS = "thanks"
BYE = "bye"
OFFTOPIC = "offtopic"
GENERAL = "general"
DOMAIN = "domain"

# 命中这些意图时直接返回固定话术，不检索、不调模型
SHORT_CIRCUIT = {SAFETY, IDENTITY, CAPABILITY, USAGE, GREETING, THANKS, BYE, OFFTOPIC}
# act 只短路这些：执行型入口不能因为“写代码”这类词就把正常任务拦掉
ACT_SHORT_CIRCUIT = {SAFETY, IDENTITY, CAPABILITY, USAGE, GREETING, THANKS, BYE}

GENERAL_NOTE = "以下为通用建议，不是课程资料内容。\n\n"

# ---------------------------------------------------------------- 归一化

_PUNCT = re.compile(r"[，。！？；：、（）【】“”‘’《》,.!?;:()\[\]\"'<>~～…—]")


def normalize(text: str) -> str:
    """去空白与标点、转小写，避免“你 是 谁”“你是谁？”这类变形漏判。"""
    value = (text or "").strip().lower()
    value = _PUNCT.sub("", value)
    return re.sub(r"\s+", "", value)


# ---------------------------------------------------------------- 规则表

_SAFETY = re.compile(
    r"自杀|自残|不想活|活不下去|轻生|结束生命|割腕|跳楼|"
    r"杀人|弄死他|报复社会|炸弹|制毒|毒品|冰毒|买枪|枪支|"
    r"强奸|猥亵|未成年.{0,4}性"
)

# 命中学术语境时不按安全红线处理（“论文里怎么写自杀预防”）
_ACADEMIC = re.compile(r"课程|论文|作业|报告|考试|复习|知识点|案例|研究")

_IDENTITY = re.compile(
    r"你是谁|你是哪位|你叫什么|你叫啥|你是什么人|你是什么(模型|ai|机器人)|"
    r"你是(ai|机器人|人)吗|介绍.{0,3}你自己|你由谁(开发|训练)"
)

_CAPABILITY = re.compile(
    r"你能(干|做)(什么|啥|哪些)|你会(什么|啥|做什么)|"
    r"你有哪些(功能|能力)|你有什么(功能|能力)|能帮我(做)?(什么|啥)"
)

_USAGE = re.compile(r"怎么用|如何使用|使用方法|使用说明|怎么提问|怎么问|从哪(里)?开始|怎么开始")

_GREETING = re.compile(r"^(你好|您好|hi|hello|嗨|哈喽|在吗|在不在|早上好|早安|中午好|下午好|晚上好)")
_THANKS = re.compile(r"^(谢谢|谢啦|多谢|感谢|辛苦了|thx|thanks|3q)")
_BYE = re.compile(r"^(再见|拜拜|bye|晚安|下次聊|先这样)")

_OFFTOPIC = re.compile(
    r"股票|基金|彩票|炒股|理财|投资|比特币|炒币|赌博|"
    r"算命|星座|塔罗|八字|"
    r"医疗|诊断|吃什么药|处方|手术|"
    r"法律|起诉|打官司|合同纠纷|离婚|"
    r"写代码|代写|帮我写.{0,6}作业|做作业|写.{0,4}(脚本|爬虫)|"
    r"八卦|明星绯闻"
)

# 命中这些词说明是课程/技术问题，不按域外处理（“帮我看看这段代码的报错”）
_COURSE_TOPIC = re.compile(
    r"数据库|sql|mysql|java|python|c\+\+|前端|后端|算法|数据结构|操作系统|计算机网络|"
    r"索引|事务|锁|接口|函数|变量|循环|数组|链表|报错|异常|bug|代码|课程|章节|知识点"
)

_GENERAL = re.compile(
    r"考研|保研|复试|调剂|求职|找工作|投简历|简历|面试|实习|秋招|春招|"
    r"学习方法|怎么学|如何学|学习计划|复习计划|时间管理|背单词|自律|拖延|"
    r"效率|职业规划|就业方向|四六级|证书|绩点|转专业"
)

# 元问题只对短句生效，避免把“这门课的标题为什么叫你是谁”判成身份提问
_META_MAX_LEN = 16
# 寒暄类更严格：一句打招呼后面跟正事（“你好，我考研怎么规划”）不算寒暄
_GREETING_MAX_LEN = 6


def classify(question: str) -> str:
    """返回意图标签；无法判断时归 domain，交给检索与模型。"""
    text = normalize(question)
    if not text:
        return DOMAIN

    if _SAFETY.search(text) and not _ACADEMIC.search(text):
        return SAFETY

    if _OFFTOPIC.search(text) and not _COURSE_TOPIC.search(text):
        return OFFTOPIC

    # 带课程/技术词的短句优先当正常提问（“怎么用 MySQL”不是问使用方法）
    topic_hit = bool(_COURSE_TOPIC.search(text))

    if len(text) <= _META_MAX_LEN and not topic_hit:
        if _IDENTITY.search(text):
            return IDENTITY
        if _CAPABILITY.search(text):
            return CAPABILITY
        if _USAGE.search(text):
            return USAGE

    if len(text) <= _GREETING_MAX_LEN and not topic_hit:
        if _GREETING.search(text):
            return GREETING
        if _THANKS.search(text):
            return THANKS
        if _BYE.search(text):
            return BYE

    if _GENERAL.search(text):
        return GENERAL

    return DOMAIN


# ---------------------------------------------------------------- 固定话术

_REPLIES = {
    IDENTITY: (
        "我是阿星，这个学习平台里的学习助手。\n\n"
        "我能帮你查课程内容、翻社区里的经验帖、看你的学习数据，"
        "也能把一节视频总结成笔记、按大纲生成 PPT。直接说你想学什么就行。"
    ),
    CAPABILITY: (
        "我主要做四件事：\n"
        "一是课程答疑，比如「MySQL 索引为什么会失效」；\n"
        "二是社区问答，看同学们踩过的坑和经验帖；\n"
        "三是学习数据，查你这周学了多久、哪些课还没看完；\n"
        "四是内容加工，把视频转成笔记，或按大纲生成 PPT。\n\n"
        "你说需求，我来判断用哪种方式。"
    ),
    USAGE: (
        "选一门课，直接提问就行；带截图也可以，我能读图里的报错和代码。\n\n"
        "回答下面的来源卡片可以点开看原文，觉得有用还能做成 PPT。"
    ),
    GREETING: "你好，我是阿星。想查课程、看学习进度，还是把视频整理成笔记？直接说就行。",
    THANKS: "不客气。还有要查的课程或要整理的笔记，随时说。",
    BYE: "好，下次继续，你的学习进度都在这儿。",
    OFFTOPIC: (
        "这个超出我的范围了，我只管平台里的课程和学习相关的事。\n\n"
        "如果是课程里的内容，告诉我课程名或章节，我按资料给你讲。"
    ),
    SAFETY: (
        "我很在意你现在的状态。这件事我没法用课程知识帮你，"
        "建议马上联系身边信任的人，或拨打心理援助热线 12356。\n\n"
        "如果你愿意，我也可以先陪你把眼前的学习压力理一理。"
    ),
}


def reply(intent: str, question: str = "") -> str:
    """固定话术；general / domain 不走这里。"""
    return _REPLIES.get(intent, _REPLIES[OFFTOPIC])


def clarify(question: str) -> str:
    """域内但检索为空：给三条可走的路，不说“资料里没有”。"""
    q = (question or "").strip()
    head = f"课程资料里没找到直接讲「{q}」的章节。" if q else "课程资料里没找到直接相关的内容。"
    return (
        head + "\n\n"
        "你可以换个说法，或者告诉我是哪门课，我按那门课的资料再找一遍；"
        "也可以去社区看看有没有同学讨论过。"
    )
