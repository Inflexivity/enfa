/**
 * Avisa a todos los repartidores cuando una sucursal publica un pedido.
 * Se dispara al crearse /pedidos/{pedidoId} en Realtime Database y manda una
 * notificación al tema "pedidos", al que se suscribe la app de repartidores.
 */
const { onValueCreated } = require("firebase-functions/v2/database");
const { logger } = require("firebase-functions");
const { initializeApp } = require("firebase-admin/app");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

const TEMA = "pedidos"; // Notificador.TEMA_PEDIDOS en la app
const CANAL = "pedidos_nuevos"; // Notificador.CANAL en la app

exports.avisarPedidoNuevo = onValueCreated("/pedidos/{pedidoId}", async (event) => {
  const pedido = event.data.val();
  if (!pedido || pedido.estado !== "PENDIENTE") return;

  const tipo = pedido.tipo === "ENTREGA" ? "Envío a cliente" : "Punto a punto";
  const cuerpo = `${pedido.sucursalNombre || "Una sucursal"}: ${pedido.descripcion || ""}`.slice(0, 120);

  await getMessaging().send({
    topic: TEMA,
    notification: { title: `Nuevo pedido · ${tipo}`, body: cuerpo },
    data: { pedidoId: event.params.pedidoId },
    android: { priority: "high", notification: { channelId: CANAL } },
  });
  logger.info("Aviso enviado", { pedidoId: event.params.pedidoId });
});
