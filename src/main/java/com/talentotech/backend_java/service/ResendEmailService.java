package com.talentotech.backend_java.service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Currency;
import java.util.Locale;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.resend.services.emails.model.SendEmailRequest;
import com.talentotech.backend_java.config.MailProperties;
import com.talentotech.backend_java.model.Address;
import com.talentotech.backend_java.model.Order;
import com.talentotech.backend_java.model.OrderItem;

/**
 * Implementación de {@link EmailService} sobre Resend.
 *
 * <p>Si el email no está configurado, el método no hace nada y deja un log en
 * nivel debug. Si Resend falla, el error se registra pero no se propaga, para
 * que un problema de email nunca haga fallar un checkout.
 */
@Service
public class ResendEmailService implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(ResendEmailService.class);
    private static final Locale ARGENTINA = Locale.forLanguageTag("es-AR");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String DEFAULT_FROM = "onboarding@resend.dev";

    private static final String ITEM_ROW_TEMPLATE = """
            <tr style="border-bottom:1px solid #f3f4f6;">
              <td style="padding:10px 0;">{{name}}</td>
              <td style="padding:10px 0; text-align:center;">{{quantity}}</td>
              <td style="padding:10px 0; text-align:right;">{{unitPrice}}</td>
              <td style="padding:10px 0; text-align:right;">{{subtotal}}</td>
            </tr>
            """;

    private static final String TOTALS_TEMPLATE = """
            <tr>
              <td style="padding:3px 0; color:#6b7280;">Subtotal</td>
              <td style="padding:3px 0; text-align:right;">{{subtotal}}</td>
            </tr>
            <tr>
              <td style="padding:3px 0; color:#6b7280;">Envío</td>
              <td style="padding:3px 0; text-align:right;">{{shipping}}</td>
            </tr>
            <tr>
              <td style="padding:3px 0; color:#6b7280;">Descuento</td>
              <td style="padding:3px 0; text-align:right;">{{discount}}</td>
            </tr>
            <tr>
              <td style="padding:12px 0 0; font-weight:bold;">Total</td>
              <td style="padding:12px 0 0; text-align:right; font-weight:bold;">{{total}}</td>
            </tr>
            """;

    private static final String ADDRESS_TEMPLATE = """
            <div style="margin-top:24px; padding:16px; background:#f9fafb; border-radius:8px; font-size:14px; line-height:1.6;">
              <strong>Envío</strong><br>
              {{recipient}}{{addressLines}}
            </div>
            """;

    private static final String NOTES_TEMPLATE = """
            <p style="margin:20px 0 0; font-size:14px;"><strong>Notas:</strong> {{notes}}</p>
            """;

    private static final String STORE_LINK_TEMPLATE = """
            <p style="margin:24px 0 0; font-size:13px; color:#6b7280;">
              Podés ver el estado de tu pedido en
              <a href="{{storeUrl}}" style="color:#2563eb;">la tienda</a>.
            </p>
            """;

    private static final String HTML_TEMPLATE = """
            <!doctype html>
            <html lang="es">
              <body style="margin:0; padding:24px; background:#f5f5f5; font-family:Arial,Helvetica,sans-serif; color:#1f2937;">
                <table role="presentation" style="width:100%; border-collapse:collapse;">
                  <tr>
                    <td align="center">
                      <table role="presentation" style="width:100%; max-width:640px; background:#ffffff; border-radius:12px; padding:32px; border-collapse:collapse;">
                        <tr>
                          <td>
                            <h1 style="margin:0 0 8px; font-size:24px; color:#111827;">¡Gracias por tu compra!</h1>
                            <p style="margin:0 0 24px; font-size:15px; color:#4b5563;">
                              Recibimos tu pedido <strong>{{orderId}}</strong>.
                            </p>

                            <table role="presentation" style="width:100%; border-collapse:collapse; font-size:14px;">
                              <thead>
                                <tr style="border-bottom:1px solid #e5e7eb; text-align:left; color:#6b7280;">
                                  <th style="padding:8px 0; font-weight:600;">Producto</th>
                                  <th style="padding:8px 0; font-weight:600; text-align:center;">Cantidad</th>
                                  <th style="padding:8px 0; font-weight:600; text-align:right;">Precio</th>
                                  <th style="padding:8px 0; font-weight:600; text-align:right;">Subtotal</th>
                                </tr>
                              </thead>
                              <tbody>{{items}}</tbody>
                            </table>

                            <table role="presentation" style="width:100%; margin-top:16px; border-collapse:collapse; font-size:14px;">
                              {{totals}}
                            </table>

                            {{shippingAddress}}
                            {{notes}}

                            <p style="margin:24px 0 0; font-size:13px; color:#6b7280;">
                              Fecha del pedido: {{date}}
                            </p>
                            {{storeLink}}
                          </td>
                        </tr>
                      </table>
                    </td>
                  </tr>
                </table>
              </body>
            </html>
            """;

    private final MailProperties properties;
    private final EmailSender sender;

    public ResendEmailService(MailProperties properties, EmailSender sender) {
        this.properties = properties;
        this.sender = sender;
    }

    @Override
    public void sendOrderConfirmation(Order order) {
        if (order == null) {
            return;
        }
        if (!properties.enabled() || !StringUtils.hasText(properties.apiKey())) {
            log.debug("Email deshabilitado o sin API key: se omite la confirmación del pedido {}",
                    order.getPublicId());
            return;
        }
        if (!StringUtils.hasText(order.getCustomerEmail())) {
            log.warn("El pedido {} no tiene email de cliente; no se envía confirmación", order.getPublicId());
            return;
        }

        try {
            SendEmailRequest.Builder builder = SendEmailRequest.builder()
                    .from(fromAddress())
                    .to(order.getCustomerEmail())
                    .subject("Recibimos tu pedido " + order.getPublicId())
                    .html(buildHtml(order))
                    .text(buildText(order));
            if (StringUtils.hasText(properties.replyTo())) {
                builder.replyTo(properties.replyTo().trim());
            }
            sender.send(builder.build());
            log.info("Confirmación del pedido {} enviada a {}", order.getPublicId(), order.getCustomerEmail());
        } catch (RuntimeException ex) {
            log.error("No se pudo enviar la confirmación del pedido {} a {}",
                    order.getPublicId(), order.getCustomerEmail(), ex);
        }
    }

    private String buildHtml(Order order) {
        return HTML_TEMPLATE
                .replace("{{orderId}}", escape(order.getPublicId()))
                .replace("{{items}}", buildItemsHtml(order))
                .replace("{{totals}}", buildTotalsHtml(order))
                .replace("{{shippingAddress}}", buildAddressHtml(order.getShippingAddress()))
                .replace("{{notes}}", buildNotesHtml(order))
                .replace("{{date}}", order.getCreatedAt() == null ? "" : DATE_FORMAT.format(order.getCreatedAt()))
                .replace("{{storeLink}}", buildStoreLinkHtml());
    }

    private String buildItemsHtml(Order order) {
        String currency = order.getCurrency();
        return order.getItems().stream()
                .map(item -> ITEM_ROW_TEMPLATE
                        .replace("{{name}}", escape(item.getProductName()))
                        .replace("{{quantity}}", Integer.toString(item.getQuantity()))
                        .replace("{{unitPrice}}", formatMoney(item.getUnitPrice(), currency))
                        .replace("{{subtotal}}", formatMoney(item.getSubtotal(), currency)))
                .collect(Collectors.joining());
    }

    private String buildTotalsHtml(Order order) {
        String currency = order.getCurrency();
        return TOTALS_TEMPLATE
                .replace("{{subtotal}}", formatMoney(order.getSubtotal(), currency))
                .replace("{{shipping}}", formatMoney(order.getShippingCost(), currency))
                .replace("{{discount}}", formatMoney(order.getDiscount(), currency))
                .replace("{{total}}", formatMoney(order.getTotal(), currency));
    }

    private String buildAddressHtml(Address address) {
        if (address == null) {
            return "";
        }
        String recipient = StringUtils.hasText(address.getRecipientName())
                ? escape(address.getRecipientName()) + "<br>"
                : "";

        StringBuilder lines = new StringBuilder();
        if (StringUtils.hasText(address.getStreet())) {
            lines.append(escape(address.getStreet())).append("<br>");
        }
        String cityLine = joinNonBlank(", ", address.getCity(), address.getState(), address.getPostalCode());
        if (StringUtils.hasText(cityLine)) {
            lines.append(escape(cityLine)).append("<br>");
        }
        if (StringUtils.hasText(address.getCountry())) {
            lines.append(escape(address.getCountry())).append("<br>");
        }
        if (StringUtils.hasText(address.getPhone())) {
            lines.append("Tel: ").append(escape(address.getPhone()));
        }

        return ADDRESS_TEMPLATE
                .replace("{{recipient}}", recipient)
                .replace("{{addressLines}}", lines.toString());
    }

    private String buildNotesHtml(Order order) {
        if (!StringUtils.hasText(order.getNotes())) {
            return "";
        }
        return NOTES_TEMPLATE.replace("{{notes}}", escape(order.getNotes()));
    }

    private String buildStoreLinkHtml() {
        if (!StringUtils.hasText(properties.storeUrl())) {
            return "";
        }
        return STORE_LINK_TEMPLATE.replace("{{storeUrl}}", escape(properties.storeUrl().trim()));
    }

    private String buildText(Order order) {
        String currency = order.getCurrency();
        StringBuilder text = new StringBuilder();
        text.append("¡Gracias por tu compra!\n\n");
        text.append("Recibimos tu pedido ").append(order.getPublicId()).append(".\n");
        if (order.getCreatedAt() != null) {
            text.append("Fecha: ").append(DATE_FORMAT.format(order.getCreatedAt())).append("\n");
        }

        text.append("\nProductos:\n");
        for (OrderItem item : order.getItems()) {
            text.append("- ")
                    .append(item.getQuantity()).append(" x ")
                    .append(item.getProductName()).append(" — ")
                    .append(formatMoney(item.getSubtotal(), currency))
                    .append("\n");
        }

        text.append("\nSubtotal: ").append(formatMoney(order.getSubtotal(), currency)).append("\n");
        text.append("Envío: ").append(formatMoney(order.getShippingCost(), currency)).append("\n");
        text.append("Descuento: ").append(formatMoney(order.getDiscount(), currency)).append("\n");
        text.append("Total: ").append(formatMoney(order.getTotal(), currency)).append("\n");

        Address address = order.getShippingAddress();
        if (address != null) {
            text.append("\nEnvío:\n");
            if (StringUtils.hasText(address.getRecipientName())) {
                text.append(address.getRecipientName()).append("\n");
            }
            if (StringUtils.hasText(address.getStreet())) {
                text.append(address.getStreet()).append("\n");
            }
            String cityLine = joinNonBlank(", ", address.getCity(), address.getState(), address.getPostalCode());
            if (StringUtils.hasText(cityLine)) {
                text.append(cityLine).append("\n");
            }
            if (StringUtils.hasText(address.getCountry())) {
                text.append(address.getCountry()).append("\n");
            }
            if (StringUtils.hasText(address.getPhone())) {
                text.append("Tel: ").append(address.getPhone()).append("\n");
            }
        }

        if (StringUtils.hasText(order.getNotes())) {
            text.append("\nNotas: ").append(order.getNotes()).append("\n");
        }
        if (StringUtils.hasText(properties.storeUrl())) {
            text.append("\n").append(properties.storeUrl().trim()).append("\n");
        }
        return text.toString();
    }

    private String fromAddress() {
        String from = StringUtils.hasText(properties.from())
                ? properties.from().trim()
                : DEFAULT_FROM;
        if (StringUtils.hasText(properties.fromName())) {
            return properties.fromName().trim() + " <" + from + ">";
        }
        return from;
    }

    private static String formatMoney(BigDecimal amount, String currencyCode) {
        if (amount == null) {
            return "";
        }
        NumberFormat format = NumberFormat.getCurrencyInstance(ARGENTINA);
        if (StringUtils.hasText(currencyCode)) {
            try {
                format.setCurrency(Currency.getInstance(currencyCode));
            } catch (IllegalArgumentException ignored) {
                // Si el código no es ISO-4217 se usa la moneda del locale.
            }
        }
        return format.format(amount);
    }

    private static String joinNonBlank(String delimiter, String... values) {
        return Arrays.stream(values)
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(delimiter));
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
