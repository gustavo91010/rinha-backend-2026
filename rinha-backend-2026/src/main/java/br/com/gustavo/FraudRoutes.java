package br.com.gustavo;

import io.quarkus.vertx.web.Route;
import io.quarkus.vertx.web.Route.HttpMethod;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class FraudRoutes {

    @Route(path = "/ready", methods = HttpMethod.GET)
    public void ready(RoutingContext ctx) {
        ctx.response().setStatusCode(200).end();
    }

    @Route(path = "/fraud-score", methods = HttpMethod.POST, consumes = "application/json")
    public void fraudScore(RoutingContext ctx) {
        try {
            io.vertx.core.buffer.Buffer buffer = ctx.body().buffer();
            if (buffer == null) {
                ctx.response().setStatusCode(400).end("Missing body");
                return;
            }
            TransactionData data = FastParser.parse(buffer);
            float[] vector = Vectorizer.vectorize(data);
            Searcher.Result result = Searcher.search(vector);
            
            ctx.response()
               .putHeader("content-type", "application/json")
               .setStatusCode(200)
               .end("{\"approved\": " + result.approved() + ", \"fraud_score\": " + result.fraudScore() + "}");
        } catch (Exception e) {
            e.printStackTrace();
            ctx.response().setStatusCode(400).end();
        }
    }
}
