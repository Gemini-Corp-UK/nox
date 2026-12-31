package chat.simplex.common.views.usersettings.networkAndServers

import chat.simplex.common.model.OperatorTag
import chat.simplex.common.model.ServerOperator
import chat.simplex.common.model.ServerProtocol
import chat.simplex.common.model.UserChatRelay
import chat.simplex.common.model.UserServer
import chat.simplex.common.views.helpers.generalGetString
import chat.simplex.res.*

private val inheritedRelayName = Regex("^SimpleX Chat Relay (\\d+)$")

fun operatorDisplayName(operator: ServerOperator): String =
  if (operator.operatorTag == OperatorTag.SimpleX || operator.tradeName == "SimpleX Chat") {
    generalGetString(MR.strings.nox_messenger)
  } else {
    operator.tradeName
  }

fun relayDisplayName(relay: UserChatRelay): String {
  val raw = relay.displayName.ifEmpty { relay.domains.firstOrNull() ?: relay.address }
  return presetRelayDisplayName(raw)
}

fun presetRelayDisplayName(name: String): String {
  val match = inheritedRelayName.matchEntire(name.trim()) ?: return name
  return String.format(generalGetString(MR.strings.chat_relay_n), match.groupValues[1])
}

fun presetServerDisplayName(servers: List<UserServer>, index: Int, protocol: ServerProtocol): String? {
  val server = servers.getOrNull(index) ?: return null
  if (!server.preset) return null
  val number = servers.take(index + 1).count { it.preset && !it.deleted }
  val template = if (protocol == ServerProtocol.XFTP) MR.strings.file_server_n else MR.strings.messaging_server_n
  return String.format(generalGetString(template), number)
}
