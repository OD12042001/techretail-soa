package com.techretail.techretail_facturacion_sunat.facturacion;

import java.io.IOException;
import java.util.Properties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.soap.server.endpoint.SoapFaultMappingExceptionResolver;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

/**
 * Publicacion del servicio SOAP contract-first (D9).
 *
 * <p>El {@link MessageDispatcherServlet} queda en {@code /ws/*}. El bean de
 * definicion se llama {@code facturacion}, por lo que Spring-WS publica el
 * WSDL en {@code /ws/facturacion.wsdl}; {@code WsdlQueryFilter} ademas atiende
 * {@code /ws/facturacion?wsdl}, la forma documentada en los contratos.</p>
 */
@Configuration
@EnableWs
public class WebServiceConfig {

    @Bean
    ServletRegistrationBean<MessageDispatcherServlet> messageDispatcherServlet(ApplicationContext contexto) {
        MessageDispatcherServlet servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(contexto);
        // El WSDL y los imports usan la URL real de la peticion, no localhost fijo.
        servlet.setTransformWsdlLocations(true);
        servlet.setTransformSchemaLocations(true);
        return new ServletRegistrationBean<>(servlet, "/ws/*");
    }

    @Bean(name = "facturacion")
    DefaultWsdl11Definition facturacionWsdl(XsdSchema facturacionSchema) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("FacturacionPort");
        wsdl.setLocationUri("/ws/facturacion");
        wsdl.setTargetNamespace(FacturacionEndpoint.NAMESPACE);
        wsdl.setSchema(facturacionSchema);
        return wsdl;
    }

    @Bean
    XsdSchema facturacionSchema() throws IOException {
        return new SimpleXsdSchema(new ClassPathResource("wsdl/facturacion.xsd"));
    }

    /** Mantiene vivo {@code /ws/facturacion?wsdl} ademas de {@code /ws/facturacion.wsdl}. */
    @Bean
    FilterRegistrationBean<WsdlQueryFilter> wsdlQueryFilter() {
        FilterRegistrationBean<WsdlQueryFilter> registro = new FilterRegistrationBean<>(new WsdlQueryFilter());
        registro.addUrlPatterns(WsdlQueryFilter.RUTA);
        registro.setOrder(0);
        return registro;
    }

    /** Una peticion invalida es culpa del cliente: SOAP Fault con detalle. */
    @Bean
    SoapFaultMappingExceptionResolver facturacionFaultResolver() {
        Properties mapeos = new Properties();
        mapeos.setProperty(FacturaRequestInvalidaException.class.getName(),
                "CLIENT,Solicitud de factura invalida,en");

        FacturacionFaultResolver resolver = new FacturacionFaultResolver();
        resolver.setExceptionMappings(mapeos);
        resolver.setOrder(0);
        return resolver;
    }
}
