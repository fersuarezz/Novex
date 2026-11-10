package giis.ips.service.invoice;

import giis.ips.domain.exception.ValidationException;
import giis.ips.domain.model.invoice.BankResponse;
import giis.ips.domain.model.invoice.ReturnedReceipt;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Respuesta del banco en XML:
 * <pre>
 * &lt;bankResponse&gt;
 *     &lt;batchId&gt;3&lt;/batchId&gt;
 *     &lt;rejected&gt;
 *         &lt;receipt&gt;&lt;receiptId&gt;7&lt;/receiptId&gt;&lt;reason&gt;Sin fondos&lt;/reason&gt;&lt;/receipt&gt;
 *     &lt;/rejected&gt;
 * &lt;/bankResponse&gt;
 * </pre>
 */
@Component
public class XmlBankResponseParser implements BankResponseParser {

    @Override
    public Set<String> extensions() {
        return Set.of("xml");
    }

    @Override
    public BankResponse parse(byte[] content) throws ValidationException {
        Element root = parseDocument(content).getDocumentElement();
        long batchId = BankResponseFields.id(childText(root, "batchId"), "batchId");

        List<ReturnedReceipt> returned = new ArrayList<>();
        NodeList receipts = root.getElementsByTagName("receipt");
        for (int i = 0; i < receipts.getLength(); i++) {
            Element receipt = (Element) receipts.item(i);
            String reason = childText(receipt, "reason");
            returned.add(new ReturnedReceipt(BankResponseFields.id(childText(receipt, "receiptId"), "receiptId"),
                    reason == null ? null : reason.strip()));
        }
        return new BankResponse(batchId, returned);
    }

    private static Document parseDocument(byte[] content) throws ValidationException {
        DocumentBuilder builder;
        try {
            // Sin DTD ni entidades externas: el fichero viene de fuera
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setExpandEntityReferences(false);
            builder = factory.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException(e);
        }
        // Con el manejador por defecto el parser escribe los errores en la consola además de lanzarlos
        builder.setErrorHandler(new DefaultHandler());
        try {
            return builder.parse(new ByteArrayInputStream(content));
        } catch (SAXException | IOException e) {
            throw new ValidationException("receipt.response.malformed", e.getMessage());
        }
    }

    /**
     * Texto del primer hijo directo con ese nombre; {@code null} si no lo tiene.
     */
    private static String childText(Element parent, String name) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Element element && element.getTagName().equals(name))
                return element.getTextContent();
        }
        return null;
    }
}
