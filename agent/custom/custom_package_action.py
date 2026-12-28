import json

from maa.agent.agent_server import AgentServer
from maa.context import Context
from maa.custom_action import CustomAction

import mfaalog


def _load_params(raw_param: object) -> dict:
    if isinstance(raw_param, dict):
        return raw_param
    if isinstance(raw_param, str) and raw_param.strip():
        try:
            parsed = json.loads(raw_param)
        except (json.JSONDecodeError, TypeError):
            return {}
        return parsed if isinstance(parsed, dict) else {}
    return {}


@AgentServer.custom_action("stop_custom_app")
class StopCustomApp(CustomAction):
    """关闭自定义包名对应的应用。

    StartApp 允许 `包名/Activity`，StopApp 只接受纯包名；这里先拆掉 Activity 再交给控制器。
    """

    def run(self, context: Context, argv: CustomAction.RunArg) -> CustomAction.RunResult:
        package = str(_load_params(argv.custom_action_param).get("package", "")).strip()
        if not package:
            mfaalog.error("[StopCustomApp] 缺少 package 参数")
            return CustomAction.RunResult(success=False)
        package = package.split("/", 1)[0]
        try:
            result = context.tasker.controller.post_stop_app(package).wait()
            mfaalog.info(f"[StopCustomApp] 已停止 {package}")
            return CustomAction.RunResult(success=result.succeeded)
        except Exception as e:
            mfaalog.error(f"[StopCustomApp] 停止 {package} 失败: {e}")
            return CustomAction.RunResult(success=False)
