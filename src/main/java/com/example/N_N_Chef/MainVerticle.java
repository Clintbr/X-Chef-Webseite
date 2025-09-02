package com.example.N_N_Chef;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.handler.StaticHandler;
import io.vertx.ext.web.handler.BodyHandler;

import java.nio.file.Files;
import java.nio.file.Paths;

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.vertx.core.json.jackson.DatabindCodec;

import io.vertx.core.AsyncResult;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.jdbc.JDBCClient;
import io.vertx.ext.sql.UpdateResult;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.SessionHandler;
import io.vertx.ext.web.sstore.LocalSessionStore;
import io.vertx.ext.web.templ.handlebars.HandlebarsTemplateEngine;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;


public class MainVerticle extends AbstractVerticle {

  private HandlebarsTemplateEngine engine;
  private JDBCClient jdbcClient;
  private JsonObject config = new JsonObject()
    .put("url", "jdbc:mariadb://ip1-dbs.mni.thm.de:3306/InfP-WS2425-24")
    .put("driver_class", "org.mariadb.jdbc.Driver")
    .put("user", "InfP-WS2425-24")
    .put("password", "4_KY)!![w0J7wipZ")
    .put("max_pool_size", 30);


  @Override
  public void start(Promise<Void> startPromise) throws Exception {
    DatabindCodec.mapper().registerModule(new JavaTimeModule());
    DatabindCodec.prettyMapper().registerModule(new JavaTimeModule());

    var router = Router.router(vertx);
    // Initialize template engine: Handlebars
    engine = HandlebarsTemplateEngine.create(vertx);

    // Setup Database driver
    jdbcClient = JDBCClient.createShared(vertx, config);
    // Use a local SessionHandler
    router.route().handler(SessionHandler.create(LocalSessionStore.create(vertx)));

    router.route("/*").handler(StaticHandler.create("webs"));
    router.route("/*").handler(StaticHandler.create("profils"));
    router.route("/*").handler(StaticHandler.create("/src/main/resources/"));


    router.get("/Xchef")
      .handler(BodyHandler.create())
      .handler(this::getIndex);
    router.get("/Xchef/:seite")
      .handler(BodyHandler.create())
      .handler(this::getseiten);
    router.get("/profil")
      .handler(BodyHandler.create())
      .handler(this::getProfil);
    router.get("/favoritenleeren/:userid")
      .handler(BodyHandler.create())
      .handler(this::favoritenleeren);
    router.get("/einkauflisteleeren/:userid")
      .handler(BodyHandler.create())
      .handler(this::einkauflisteleeren);
    router.get("/einkaufliste/:nutzer_id")
      .handler(BodyHandler.create())
      .handler(this::ineinkaufliste);
    router.get("/deleteeinkaufliste/:rezept_id")
      .handler(BodyHandler.create())
      .handler(this::deleteeinkaufliste);
    router.get("/register")
      .handler(BodyHandler.create())
      .handler(this::register);
    router.get("/logout")
      .handler(BodyHandler.create())
      .handler(this::logout);
    router.get("/favoriten/:rezept_id")
      .handler(BodyHandler.create())
      .handler(this::infavoriten);
    router.get("/getrezepterstellen")
      .handler(BodyHandler.create())
      .handler(this::getrezepterstellen);
    router.get("/rezepte/:id")
      .handler(BodyHandler.create())
      .handler(this::getrezept);
    router.get("/deletefavoriten/:rezept_id")
      .handler(BodyHandler.create())
      .handler(this::deletefavoriten);
    router.get("/delete/:element/:rezept_id/:element_id")
      .handler(BodyHandler.create())
      .handler(this::deleteelement);
    router.get("/deletebewertung/:rezept_id")
      .handler(BodyHandler.create())
      .handler(this::deletebewertungX);
    router.get("/deleteAccount")
      .handler(BodyHandler.create())
      .handler(this::deleteaccount);
    router.post("/updatekommentar/:rezept_id/:kommentar_id")
      .handler(BodyHandler.create())
      .handler(this::updatekommentar);
    router.post("/kommentieren/:rezept_id")
      .handler(BodyHandler.create())
      .handler(this::commentieren);
    router.post("/bewerten/:rezept_id")
      .handler(BodyHandler.create())
      .handler(this::bewerten);
    router.post("/updaterezepte/:element/:rezeptid")
      .handler(BodyHandler.create())
      .handler(this::rezeptUpdate);
    router.post("/erstellrezept")
      .handler(BodyHandler.create())
      .handler(this::rezepterstellen);
    router.post("/updaterezepte/:rezeptinfo")
      .handler(BodyHandler.create())
      .handler(this::getrezept);
    router.post("/signIn")
      .handler(BodyHandler.create())
      .handler(this::signIn);
    router.post("/signUp")
      .handler(BodyHandler.create())
      .handler(this::signUp);
    router.post("/userUpdate/:name")
      .handler(BodyHandler.create())
      .handler(this::userUpdate);



    vertx.createHttpServer().requestHandler(router)
      .listen(8888).onComplete(http -> {
        if (http.succeeded()) {
          startPromise.complete();
          System.out.println("HTTP server started on port 8888");
        } else {
          startPromise.fail(http.cause());
      }
    });
  }

  /**
   * @api {post} /logout Benutzer ausloggen
   * @apiName Logout
   * @apiGroup user
   *
   * @apiDescription Diese API beendet die Benutzersitzung und leitet auf die Login-Seite um.
   *
   * @apiSuccess {String} title Nachricht zur Bestätigung des Logouts.
   * @apiSuccess {File} login.hbs Gerenderte Login-Seite.
   *
   * @apiError (500) InternalServerError Fehler beim Rendern der Vorlage.
   */

  private void logout(RoutingContext ctx) {
    ctx.session().destroy();
    ctx.put("title", "You are logged out");
    engine.render(ctx.data(), "templates/login.hbs", template -> {
      ctx.response().setStatusCode(500).putHeader("Content-Type", "text/html").end(template.result());
    });
  }

  /**
   * @api {delete} /account Delete user account
   * @apiName DeleteAccount
   * @apiGroup Authentication
   *
   * @apiParam {String} userid User's unique ID (from session).
   *
   * @apiSuccess {String} title Confirmation message after account deletion.
   *
   * @apiError {String} message Error message if account deletion fails.
   * @apiError {Number} statusCode HTTP status code of the response.
   */

  private void deleteaccount(RoutingContext ctx) {
    var userid = ctx.session().get("userid");
    var query = "DELETE FROM nutzer WHERE id = ?;";
    var args = new JsonArray(List.of(userid));
    if(userid != null) {
      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          ctx.session().destroy();
          engine.render(ctx.data(), "templates/vermissen.hbs", template -> {
            ctx.response().setStatusCode(401).putHeader("Content-Type", "text/html").end(template.result());
          });
        } else {
          ctx.fail(res.cause());
        }
      });
    }
  }

  /**
   * @api {delete} /favoriten/:rezept_id Delete a favorite recipe
   * @apiName DeleteFavorite
   * @apiGroup Favorites
   *
   * @apiParam {String} rezept_id The unique ID of the recipe to be removed from favorites.
   * @apiParam {String} userid The user's unique ID (from session).
   *
   * @apiSuccess {String} message Redirects to the favorites page after successfully removing the recipe.
   *
   * @apiError {String} message Error message if user is not logged in or something fails.
   * @apiError {Number} statusCode HTTP status code of the response (e.g., 400 if the user is not logged in).
   */

  private void deletefavoriten(RoutingContext ctx) {
    var userid = ctx.session().get("userid");
    var rezept_id = ctx.pathParam("rezept_id");
    var query = "DELETE FROM favoriten WHERE rezept_id = ? AND nutzer_id = ?;";
    var args = new JsonArray(List.of(rezept_id, userid));
    if(userid != null) {
      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          ctx.redirect("/Xchef/favoriten");
        } else {
          ctx.redirect("/Xchef/favoriten");
        }
      });
    } else {
      ctx.fail(400);
    }
  }

  /**
   * @api {delete} /einkaufliste/:rezept_id Delete a recipe from the shopping list
   * @apiName DeleteShoppingListItem
   * @apiGroup ShoppingList
   *
   * @apiParam {String} rezept_id The unique ID of the recipe to be removed from the shopping list.
   * @apiParam {String} userid The user's unique ID (from session).
   *
   * @apiSuccess {String} message Confirmation message after successfully deleting the item.
   *
   * @apiError {String} message Error message if the user is not logged in or if something fails.
   * @apiError {Number} statusCode HTTP status code of the response (e.g., 400 if the user is not logged in).
   */

  private void deleteeinkaufliste(RoutingContext ctx) {
    var userid = ctx.session().get("userid");
    var rezept_id = ctx.pathParam("rezept_id");
    var query = "DELETE FROM einkaufliste WHERE rezept_id = ? AND nutzer_id = ?;";
    var args = new JsonArray(List.of(rezept_id, userid));
    if(userid != null) {
      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          engine.render(ctx.data(), "templates/vermissen.hbs", result -> {
            if (result.succeeded()) {
              ctx.response().putHeader("Content-Type", "text/html").end(result.result());
            } else {
              ctx.redirect("/Xchef/startseite");
            }
          });
          ctx.redirect("/Xchef/");
        } else {
          ctx.redirect("/Xchef/");
        }
      });
    } else {
      ctx.fail(400);
    }
  }

  /**
   * @api {delete} /favoritenleeren/:userid Clear all favorites for a user
   * @apiName ClearFavorites
   * @apiGroup Favorites
   *
   * @apiParam {String} userid The user's unique ID (from session).
   *
   * @apiSuccess {String} message Confirmation message after successfully clearing the favorites.
   *
   * @apiError {String} message Error message if the user is not logged in or something fails.
   * @apiError {Number} statusCode HTTP status code of the response (e.g., 400 if the user is not logged in).
   */

  private void favoritenleeren(RoutingContext ctx) {
    var userid = ctx.session().get("userid");
    var query = "DELETE FROM favoriten WHERE nutzer_id = ?;";
    var args = new JsonArray(List.of(userid));
    if(userid != null) {
      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          ctx.redirect("/Xchef/favoriten");
        } else {
          ctx.redirect("/Xchef/favoriten");
        }
      });
    } else {
      ctx.fail(400);
    }
  }

  /**
   * @api {delete} /einkaufliste/clear Clear all items from the shopping list
   * @apiName ClearShoppingList
   * @apiGroup ShoppingList
   *
   * @apiParam {String} userid The user's unique ID (from session).
   *
   * @apiSuccess {String} message Confirmation message after successfully clearing the shopping list.
   *
   * @apiError {String} message Error message if the user is not logged in or something fails.
   * @apiError {Number} statusCode HTTP status code of the response (e.g., 400 if the user is not logged in).
   */
  private void einkauflisteleeren(RoutingContext ctx) {
    var userid = ctx.session().get("userid");
    var query = "DELETE FROM einkaufliste WHERE nutzer_id = ?;";
    var args = new JsonArray(List.of(userid));
    if(userid != null) {
      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          ctx.redirect("/Xchef/einkaufsliste");
        } else {
          ctx.redirect("/Xchef/einkaufsliste");
        }
      });
    } else {
      ctx.fail(400);
    }
  }
  /**
   * @api {post} /einkaufliste/:rezept_id Add recipe to shopping list
   * @apiName AddToShoppingList
   * @apiGroup ShoppingList
   *
   * @apiDescription Adds a recipe to the shopping list of the currently logged-in user.
   *
   * @apiParam {String} rezept_id The unique ID of the recipe to be added to the shopping list.
   *
   * @apiSuccess (Redirect) {String} /Xchef/startseite Redirects to the homepage after successfully adding the recipe.
   *
   * @apiError (Error 400) {String} BadRequest If the user is not logged in (user ID is 0).
   * @apiError (Error 500) {String} InternalServerError If the database operation fails.
   */

  private void ineinkaufliste(RoutingContext ctx) {
    int userId = ctx.session().get("userid");
    String rezept_id = ctx.pathParam("rezept_id");
    var query = "INSERT INTO einkaufliste (nutzer_id, rezept_id) VALUES (?, ?);";
    var args = new JsonArray(List.of(userId, rezept_id));
    if(userId != 0) {
      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          ctx.redirect("/Xchef/startseite");
        } else {
          ctx.redirect("/Xchef/startseite");
        }
      });
    } else {
      ctx.fail(400);
    }
  }
  /**
   * @api {post} /favoriten/:rezept_id Add recipe to favorites
   * @apiName AddToFavorites
   * @apiGroup Favorites
   *
   * @apiDescription Adds a recipe to the favorites list of the currently logged-in user.
   *
   * @apiParam {String} rezept_id The unique ID of the recipe to be added to the favorites list.
   *
   * @apiSuccess (Redirect) {String} /Xchef Redirects to the homepage after successfully adding the recipe.
   *
   * @apiError (Error 400) {String} BadRequest If the user is not logged in (user ID is 0).
   * @apiError (Error 500) {String} InternalServerError If the database operation fails.
   */
  private void infavoriten(RoutingContext ctx) {
    int userId = ctx.session().get("userid");
    String rezept_id = ctx.pathParam("rezept_id");
    var query = "INSERT INTO favoriten (nutzer_id, rezept_id) VALUES (?, ?);";
    var args = new JsonArray(List.of(userId, rezept_id));
    if(userId != 0) {
      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          ctx.redirect("/Xchef");
        } else {
          ctx.redirect("/Xchef");
        }
      });
    } else {
      ctx.fail(400);
    }
  }
  /**
   * @api {get} /einkaufliste Get shopping list
   * @apiName GetShoppingList
   * @apiGroup ShoppingList
   *
   * @apiDescription Retrieves the shopping list for the currently logged-in user, including recipe details and ingredients.
   *
   * @apiSuccess {String} nutzername The username of the logged-in user.
   * @apiSuccess {Object[]} einkauflisteinfo List of recipe details in the shopping list.
   * @apiSuccess {String} einkauflisteinfo.rezept_id The unique ID of the recipe.
   * @apiSuccess {String} einkauflisteinfo.nutzer_id The unique ID of the user who added the recipe.
   * @apiSuccess {String} einkauflisteinfo.rezept_name The name of the recipe.
   * @apiSuccess {String} einkauflisteinfo.land The country of origin of the recipe.
   * @apiSuccess {String} einkauflisteinfo.typ1 The first type/category of the recipe.
   * @apiSuccess {String} einkauflisteinfo.typ2 The second type/category of the recipe.
   * @apiSuccess {Integer} einkauflisteinfo.bewertung The rating of the recipe.
   * @apiSuccess {Integer} einkauflisteinfo.bewertung1 The first star rating value.
   * @apiSuccess {Integer} einkauflisteinfo.bewertung2 The second star rating value.
   * @apiSuccess {Integer} einkauflisteinfo.bewertung3 The third star rating value.
   * @apiSuccess {Integer} einkauflisteinfo.bewertung4 The fourth star rating value.
   * @apiSuccess {Integer} einkauflisteinfo.bewertung5 The fifth star rating value.
   * @apiSuccess {String} einkauflisteinfo.kochzeit The cooking time of the recipe.
   * @apiSuccess {String} einkaufliste A string listing all ingredients to be bought.
   *
   * @apiError (Error 400) {String} BadRequest If the user is not logged in (user ID is 0).
   * @apiError (Error 500) {String} InternalServerError If the database query fails.
   */

  private void geteinkaufliste(RoutingContext ctx) {
    int userId = ctx.session().get("userid");
    if(userId != 0) {
      var args = new JsonArray(List.of(userId));
      var query = "SELECT r.rezept_id, r.nutzer_id, r.rezept_name, r.land, r.zutaten, r.typ1, r.typ2, r.bewertung, r.kochzeit FROM rezepte r JOIN einkaufliste e ON r.rezept_id = e.rezept_id WHERE e.nutzer_id = ?;";
      System.out.println("QUERY: " + query + " with args: " + args);
      List<JsonObject> infos = new ArrayList<>();
      jdbcClient.queryWithParams(query, args, res -> {
        String einkaufliste = "Zu kaufen sind: ";
        if (res.succeeded()) {
          var rows = res.result().getRows();
          for(var row: rows) {
            System.out.println(row);
            einkaufliste = einkaufliste + row.getString("zutaten");
            int bewertung = row.getInteger("bewertung");
            int[] bewertungs = {4,4,4,4,4};
            for(int i = 1; i <= bewertung ; i++) {
              bewertungs[i - 1] = 3;
            }
            System.out.println(bewertung + ":-- " + bewertungs);
            infos.add( new JsonObject().put("rezept_id", Integer.toString(row.getInteger("rezept_id")))
              .put("nutzer_id", Integer.toString(row.getInteger("nutzer_id")))
              .put("rezept_name", row.getString("rezept_name"))
              .put("land", row.getString("land"))
              .put("typ1", row.getString("typ1"))
              .put("typ2", row.getString("typ2"))
              .put("bewertung", row.getInteger("bewertung"))
              .put("bewertung1", bewertungs[0])
              .put("bewertung2", bewertungs[1])
              .put("bewertung3", bewertungs[2])
              .put("bewertung4", bewertungs[3])
              .put("bewertung5", bewertungs[4])
              .put("kochzeit", row.getString("kochzeit"))
            );
          }
          System.out.println("\n getStarted!!!!!!!!!!!!!!!");
          System.out.println(infos);
          String nutzername = ctx.session().get("username");
          nutzername = nutzername.toUpperCase();
          ctx.put("nutzername", nutzername);
          ctx.put("einkauflisteinfo", infos);
          ctx.put("userid", userId);
          ctx.put("einkaufliste", einkaufliste);
          engine.render(ctx.data(), "templates/einkaufliste.hbs", result -> {
            if (result.succeeded()) {
              ctx.response().putHeader("Content-Type", "text/html").end(result.result());
            } else {
              ctx.redirect("/Xchef/startseite");
            }
          });
        } else {
          ctx.fail(500);
        }
      });
    }
  }
  /**
   * @api {get} /favoriten Get favorite recipes
   * @apiName GetFavorites
   * @apiGroup Favorites
   *
   * @apiDescription Retrieves the list of favorite recipes for the currently logged-in user, including recipe details.
   *
   * @apiSuccess {String} nutzername The username of the logged-in user.
   * @apiSuccess {Object[]} favoriteninfo List of favorite recipe details.
   * @apiSuccess {String} favoriteninfo.rezept_id The unique ID of the recipe.
   * @apiSuccess {String} favoriteninfo.nutzer_id The unique ID of the user who added the recipe.
   * @apiSuccess {String} favoriteninfo.rezept_name The name of the recipe.
   * @apiSuccess {String} favoriteninfo.land The country of origin of the recipe.
   * @apiSuccess {String} favoriteninfo.typ1 The first type/category of the recipe.
   * @apiSuccess {String} favoriteninfo.typ2 The second type/category of the recipe.
   * @apiSuccess {Integer} favoriteninfo.bewertung The rating of the recipe.
   * @apiSuccess {Integer} favoriteninfo.bewertung1 The first star rating value.
   * @apiSuccess {Integer} favoriteninfo.bewertung2 The second star rating value.
   * @apiSuccess {Integer} favoriteninfo.bewertung3 The third star rating value.
   * @apiSuccess {Integer} favoriteninfo.bewertung4 The fourth star rating value.
   * @apiSuccess {Integer} favoriteninfo.bewertung5 The fifth star rating value.
   * @apiSuccess {String} favoriteninfo.kochzeit The cooking time of the recipe.
   *
   * @apiError (Error 400) {String} BadRequest If the user is not logged in (user ID is 0).
   * @apiError (Error 500) {String} InternalServerError If the database query fails.
   */
  private void getfavoriten(RoutingContext ctx) {
    int userId = ctx.session().get("userid");
    if(userId != 0) {
      var args = new JsonArray(List.of(userId));
      var query = "SELECT r.rezept_id, r.nutzer_id, r.rezept_name, r.land, r.typ1, r.typ2, r.bewertung, r.kochzeit FROM rezepte r JOIN favoriten f ON r.rezept_id = f.rezept_id WHERE f.nutzer_id = ?;";
      System.out.println("QUERY: " + query + " with args: " + args);
      List<JsonObject> infos = new ArrayList<>();
      jdbcClient.queryWithParams(query, args, res -> {
        if (res.succeeded()) {
          var rows = res.result().getRows();
          for(var row: rows) {
            System.out.println(row);

            int bewertung = row.getInteger("bewertung");
            int[] bewertungs = {4,4,4,4,4};
            for(int i = 1; i <= bewertung ; i++) {
              bewertungs[i - 1] = 3;
            }
            System.out.println(bewertung + ":-- " + bewertungs);
            infos.add( new JsonObject().put("rezept_id", Integer.toString(row.getInteger("rezept_id")))
              .put("nutzer_id", Integer.toString(row.getInteger("nutzer_id")))
              .put("rezept_name", row.getString("rezept_name"))
              .put("land", row.getString("land"))
              .put("typ1", row.getString("typ1"))
              .put("typ2", row.getString("typ2"))
              .put("bewertung", row.getInteger("bewertung"))
              .put("bewertung1", bewertungs[0])
              .put("bewertung2", bewertungs[1])
              .put("bewertung3", bewertungs[2])
              .put("bewertung4", bewertungs[3])
              .put("bewertung5", bewertungs[4])
              .put("kochzeit", row.getString("kochzeit"))
            );
          }
          System.out.println("\n getStarted!!!!!!!!!!!!!!!");
          System.out.println(infos);
          String nutzername = ctx.session().get("username");
          nutzername = nutzername.toUpperCase();
          ctx.put("nutzername", nutzername);
          ctx.put("favoriteninfo", infos);
          ctx.put("userid", userId);
          engine.render(ctx.data(), "templates/favoriten.hbs", result -> {
            if (result.succeeded()) {
              ctx.response().putHeader("Content-Type", "text/html").end(result.result());
            } else {
              ctx.redirect("/Xchef/startseite");
            }
          });
        } else {
          ctx.fail(500);
        }
      });
    }
  }
  /**
   * @api {post} /kommentieren/:rezept_id Rezept kommentieren
   * @apiName Kommentieren
   * @apiGroup Kommentare
   *
   * @apiDescription Diese API ermöglicht es einem angemeldeten Benutzer, einen Kommentar zu einem Rezept hinzuzufügen.
   *
   * @apiParam {Number} rezept_id Die ID des Rezepts, das kommentiert wird (Pfad-Parameter).

   *
   * @apiSuccess {String} redirect Weiterleitung zur Rezeptseite nach erfolgreicher Speicherung.
   *
   * @apiError (400) BadRequest Wenn der Benutzer nicht angemeldet ist.
   * @apiError (500) InternalServerError Fehler bei der Datenbankverarbeitung.
   */
  private void commentieren(RoutingContext ctx) {
    int nutzerid = ctx.session().get("userid");
    var rezeptid = ctx.pathParam("rezept_id");
    var kommentar = ctx.request().getFormAttribute("kommentar");

      if(nutzerid != 0) {
        var query = "INSERT INTO kommentare_rezepte (rezept_id, nutzer_id, text) VALUES (?, ?, ?);";
        var args = new JsonArray(List.of(rezeptid, nutzerid, kommentar));
        System.out.println("QUERY: " + query + " with args: " + args);
        jdbcClient.updateWithParams(query, args, res -> {
          if (res.succeeded()) {
            ctx.redirect("/rezepte/" + rezeptid);
          } else {
            ctx.redirect("/rezepte/" + rezeptid);
          }
        });
      } else {
        ctx.fail(400);
      }
  }

  /**
   * @api {delete} /deletebewertung/:rezept_id Bewertung löschen
   * @apiName DeleteBewertung
   * @apiGroup Bewertungen
   *
   * @apiDescription Diese API ermöglicht es einem angemeldeten Benutzer, seine Bewertung zu einem bestimmten Rezept zu löschen.
   *
   * @apiParam {Number} rezept_id Die ID des Rezepts, dessen Bewertung gelöscht werden soll (Pfad-Parameter).
   *
   * @apiSuccess {String} redirect Weiterleitung zur Rezeptseite nach erfolgreicher Löschung.
   *
   * @apiError (400) BadRequest Wenn der Benutzer nicht angemeldet ist.
   * @apiError (500) InternalServerError Fehler bei der Datenbankverarbeitung.
   */

  private void deletebewertungX(RoutingContext ctx) {
    System.out.println("delllllllllllllllllllllelllllllllllllllllllllllllllel \n\n\n\n\n");
    int nutzerid = ctx.session().get("userid");
    String rezeptid = ctx.pathParam("rezept_id");
    if(nutzerid != 0) {
      var query = "DELETE FROM bewertung_rezepte WHERE nutzer_id = ? AND rezept_id = ?;";
      var args = new JsonArray(List.of(nutzerid, rezeptid));
      System.out.println("QUERY: " + query + " with args: " + args);
      jdbcClient.updateWithParams(query, args, res -> {
        updateBewertung(ctx, nutzerid, Integer.parseInt(rezeptid));
        if (res.succeeded()) {
          ctx.redirect("/rezepte/" + rezeptid);
        } else {
          ctx.redirect("/rezepte/" + rezeptid);
        }
      });
    } else {
      ctx.fail(400);
    }
  }


  /**
   * @api {delete} /delete/:element/:element_id/:rezept_id Delete element
   * @apiName DeleteElement
   * @apiGroup Management
   *
   * @apiDescription Deletes a specific element (comment or recipe) based on the provided parameters.
   *
   * @apiParam {String} element The type of element to delete (e.g., "kommentar", "rezept").
   * @apiParam {Integer} element_id The unique ID of the element to delete.
   * @apiParam {Integer} rezept_id The unique ID of the recipe (used for redirection after deletion).
   *
   * @apiSuccess (Redirect) {String} /rezepte/:rezept_id Redirects to the recipe page if a recipe is deleted.
   * @apiSuccess (Redirect) {String} /Xchef/meine_rezepte Redirects to the user's recipe list if a comment is deleted.
   *
   * @apiError (Error 400) {String} BadRequest If the user is not logged in (user ID is 0) or the element type is invalid.
   * @apiError (Error 500) {String} InternalServerError If the database operation fails.
   */

  private void deleteelement(RoutingContext ctx) {
    int nutzerid = ctx.session().get("userid");
    String element = ctx.pathParam("element");
    int elementid = Integer.parseInt(ctx.pathParam("element_id"));
    int rezept_id = Integer.parseInt(ctx.pathParam("rezept_id"));
    var query = "DELETE FROM bewertung_rezepte WHERE nutzer_id = ?;";
    var args = new JsonArray(List.of(elementid));
    if(element.equals("kommentar")){
      query = "DELETE FROM kommentare_rezepte WHERE kommentar_id = ?;";
      args = new JsonArray(List.of(elementid));
    } else if(element.equals("rezept")){
      query = "DELETE FROM rezepte WHERE rezept_id = ?;";
      args = new JsonArray(List.of(elementid));
    } else {
      ctx.fail(400);
    }
    if(nutzerid != 0) {
      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          if(element.equals("rezept")) {
            ctx.redirect("/rezepte/" + rezept_id);
          } else {
            ctx.redirect("Xchef/meine_rezepte");
          }
        } else {
          ctx.redirect("/Xchef/starseite");
        }
      });
    } else {
      ctx.fail(400);
    }
  }

  /**
   * @api {post} /updateBewertung/:rezeptid Bewertung aktualisieren
   * @apiName UpdateBewertung
   * @apiGroup Bewertungen
   *
   * @apiDescription Aktualisiert die durchschnittliche Bewertung eines Rezepts basierend auf den Benutzerbewertungen.
   *

   * @apiParam {Integer} rezeptid Die eindeutige ID des Rezepts, das aktualisiert werden soll.
   *
   * @apiSuccess (Redirect) {String} /rezepte/:rezeptid Leitet zur Rezeptseite weiter, nachdem die Bewertung aktualisiert wurde.
   *
   * @apiError (Error 400) {String} BadRequest Wenn der Benutzer nicht eingeloggt ist (user ID ist 0).
   * @apiError (Error 500) {String} InternalServerError Wenn der Datenbankvorgang fehlschlägt.
   */

  private void updateBewertung(RoutingContext ctx, int nutzerid, int rezeptid) {
    if(nutzerid != 0) {
      var countquery = "SELECT COUNT(nutzer_id) AS anzahl_nutzer, SUM(bewertung) AS summe_bewertungen FROM bewertung_rezepte WHERE rezept_id = ?;";
      var countargs = new JsonArray(List.of(rezeptid));
      System.out.println("QUERY: " + countquery + " with args: " + countargs);
      jdbcClient.queryWithParams(countquery, countargs, res -> {
        if(res.succeeded()){
          var row = res.result().getRows().getFirst();
          int anzahl_nutzer = row.getInteger("anzahl_nutzer");
          int summe_bewertungen = row.getInteger("summe_bewertungen");
          int finale_bewertung = (int)(anzahl_nutzer/summe_bewertungen);
          var query = "UPDATE rezepte SET bewertung = ? WHERE id = ?;";
          var args = new JsonArray(List.of(finale_bewertung, rezeptid));
          jdbcClient.updateWithParams(query, args, result -> {
          });
        } else {
          ctx.redirect("/rezepte/" + rezeptid);
        }
      });
    } else {
      ctx.fail(400);
    }
  }
  /**
   * @api {delete} /deletebewertung/:nutzerid/:rezeptid Bewertung löschen
   * @apiName DeleteBewertung
   * @apiGroup Bewertungen
   *
   * @apiDescription Löscht die Bewertung eines bestimmten Benutzers für ein Rezept.
   *
   * @apiParam {Integer} nutzerid Die eindeutige ID des Benutzers, dessen Bewertung gelöscht werden soll.
   * @apiParam {Integer} rezeptid Die eindeutige ID des Rezepts, für das die Bewertung gelöscht werden soll.
   *
   * @apiSuccess (Redirect) {String} /rezepte/:rezeptid Leitet zur Rezeptseite weiter, nachdem die Bewertung gelöscht wurde.
   *
   * @apiError (Error 400) {String} BadRequest Wenn der Benutzer nicht eingeloggt ist (nutzerid ist 0).
   * @apiError (Error 500) {String} InternalServerError Wenn der Datenbankvorgang fehlschlägt.
   */
  private void deletebewertung(RoutingContext ctx, int nutzerid, int rezeptid) {
    if(nutzerid != 0) {
      var query = "DELETE FROM bewertung_rezepte WHERE nutzer_id = ? AND rezept_id = ?;";
      var args = new JsonArray(List.of(nutzerid, rezeptid));
      System.out.println("QUERY: " + query + " with args: " + args);
      jdbcClient.updateWithParams(query, args, res -> {
        if(res.succeeded()){
          ctx.redirect("/rezepte/" + rezeptid);
        } else {
          ctx.redirect("/rezepte/" + rezeptid);
        }
      });
    } else {
      ctx.fail(400);
    }
  }
  /**
   * @api {put} /updatekommentar/:rezept_id/:kommentar_id Kommentar aktualisieren
   * @apiName UpdateKommentar
   * @apiGroup Kommentare
   *
   * @apiDescription Aktualisiert den Text eines vorhandenen Kommentars für ein Rezept.
   *
   * @apiParam {String} rezept_id Die eindeutige ID des Rezepts, zu dem der Kommentar gehört.
   * @apiParam {String} kommentar_id Die eindeutige ID des Kommentars, der aktualisiert werden soll.
   * @apiParam {String} kommentar Der neue Text des Kommentars (aus dem Formular).
   *
   * @apiSuccess (Redirect) {String} /rezepte/:rezept_id Leitet zur Rezeptseite weiter, nachdem der Kommentar aktualisiert wurde.
   *
   * @apiError (Error 400) {String} BadRequest Wenn der Benutzer nicht eingeloggt ist (nutzerid ist 0).
   * @apiError (Error 500) {String} InternalServerError Wenn der Datenbankvorgang fehlschlägt.
   */
  private void updatekommentar(RoutingContext ctx) {
    String rezeptid = ctx.pathParam("rezept_id");
    int nutzerid = ctx.session().get("userid");
    String kommentarid = ctx.pathParam("kommentar_id");
    var kommentar = ctx.request().getFormAttribute("kommentar");

    if(nutzerid != 0) {
      var query = "UPDATE kommentare_rezepte SET text = " + "'" + kommentar + "'" + " WHERE kommentar_id = ?;";
      var args = new JsonArray(List.of(Integer.parseInt(kommentarid)));

      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          ctx.redirect("/rezepte/" + rezeptid);
        } else {
          ctx.redirect("/rezepte/" + rezeptid);
        }
      });
    } else {
      ctx.fail(400);
    }
  }
  /**
   * @api {post} /bewerten/:rezept_id Bewertung abgeben
   * @apiName Bewerten
   * @apiGroup Bewertungen
   *
   * @apiDescription Ermöglicht einem Benutzer, eine Bewertung für ein Rezept abzugeben oder zu aktualisieren.
   *
   * @apiParam {String} rezept_id Die eindeutige ID des Rezepts, das bewertet werden soll.
   * @apiParam {String} bewertung Die Bewertung (aus dem Formular).
   *
   * @apiSuccess (Redirect) {String} /rezepte/:rezept_id Leitet zur Rezeptseite weiter, nachdem die Bewertung abgegeben wurde.
   *
   * @apiError (Error 400) {String} BadRequest Wenn der Benutzer nicht eingeloggt ist (nutzerid ist 0).
   * @apiError (Error 500) {String} InternalServerError Wenn der Datenbankvorgang fehlschlägt.
   */
  private void bewerten(RoutingContext ctx) {
    int nutzerid = ctx.session().get("userid");
    String rezeptid = ctx.pathParam("rezept_id");
    deletebewertung(ctx, nutzerid, Integer.parseInt(rezeptid));
    var bewertung = ctx.request().getFormAttribute("bewertung");
    if(nutzerid != 0) {
      var query = "INSERT INTO bewertung_rezepte (rezept_id, nutzer_id, bewertung) VALUES (?, ?, ?);";
      var args = new JsonArray(List.of(rezeptid, nutzerid, bewertung));
      System.out.println("QUERY: " + query + " with args: " + args);
      jdbcClient.updateWithParams(query, args, res -> {
        updateBewertung(ctx, nutzerid, Integer.parseInt(rezeptid));
        if (res.succeeded()) {
          ctx.redirect("/rezepte/" + rezeptid);
        } else {
          ctx.redirect("/rezepte/" + rezeptid);
        }
      });
    } else {
      ctx.fail(400);
    }
  }
  /**
   * @api {get} / Index-Seite anzeigen
   * @apiName GetIndex
   * @apiGroup Seiten
   *
   * @apiDescription Zeigt die Startseite an. Wenn der Benutzer nicht eingeloggt ist, wird die Login-Seite angezeigt.
   *
   * @apiSuccess {String} html Die gerenderte HTML-Seite (entweder Login oder Startseite).
   */
  private void getIndex(RoutingContext ctx) {
    String username = ctx.session().get("username");
    if(username == null) {
      // No active login, show login form
      engine.render(ctx.data(), "templates/login.hbs", template -> {
        ctx.response().setStatusCode(200).putHeader("Content-Type", "text/html").end(template.result());
      });
    } else {
      engine.render(ctx.data(), "templates/startseite.hbs", template -> {
        ctx.response().setStatusCode(200).putHeader("Content-Type", "text/html").end(template.result());
      });
    }
  }
  /**
   * @api {get} /seiten/:seite Seiten anzeigen
   * @apiName GetSeiten
   * @apiGroup Seiten
   *
   * @apiDescription Zeigt verschiedene Seiten der Anwendung basierend auf dem übergebenen Parameter an.
   *
   * @apiParam {String} seite Der Name der Seite, die angezeigt werden soll (z. B. "startseite", "meine_rezepte", "favoriten").
   *
   * @apiSuccess {String} html Die gerenderte HTML-Seite.
   */
  private void getseiten(RoutingContext ctx) {
    var seite = ctx.pathParam("seite");
    if(seite.equals("startseite")) {
      getStartseite(ctx);
    } else if(seite.equals("meine_rezepte")) {
      getmeinerezepte(ctx);
    } else if (seite.equals("gastStartseite")) {
      getGastStartseite(ctx);
    } else if (seite.equals("favoriten")) {
      getfavoriten(ctx);
    } else if (seite.equals("einkaufsliste")) {
      geteinkaufliste(ctx);
    } else {
      ctx.response()
        .setStatusCode(404)
        .putHeader("Content-Type", "text/html")
        .end("NOT FOUND!");;
    }
  }
  /**
   * @api {get} /rezepterstellen Rezept-Erstellungsseite anzeigen
   * @apiName GetRezepterstellen
   * @apiGroup Rezepte
   *
   * @apiDescription Zeigt die Seite zur Erstellung eines neuen Rezepts an, wenn der Benutzer eingeloggt ist.
   *
   * @apiSuccess {String} html Die gerenderte HTML-Seite zur Rezepterstellung.
   *
   * @apiError (Redirect) {String} /signUp Wenn der Benutzer nicht eingeloggt ist.
   */
  private void getrezepterstellen(RoutingContext ctx) {
    String username = ctx.session().get("username");
    if(username != null) {
      // No active login, show login form
      engine.render(ctx.data(), "templates/rezepterstellung.hbs", template -> {
        ctx.response().setStatusCode(200).putHeader("Content-Type", "text/html").end(template.result());
      });
    } else {
      ctx.redirect("/signUp");
    }
  }
  /**
   * @api {put} /rezeptUpdate/:element/:rezeptid Rezept aktualisieren
   * @apiName RezeptUpdate
   * @apiGroup Rezepte
   *
   * @apiDescription Aktualisiert bestimmte Daten eines Rezepts (z. B. Typ, Name, Zutaten).
   *
   * @apiParam {String} element Der zu aktualisierende Datentyp (z. B. "typ", "zutaten").
   * @apiParam {String} rezeptid Die eindeutige ID des Rezepts, das aktualisiert werden soll.
   *
   * @apiSuccess (Redirect) {String} /rezepte/:rezeptid Leitet zur Rezeptseite weiter, nachdem die Aktualisierung erfolgreich war.
   *
   * @apiError (Redirect) {String} /signIn Wenn der Benutzer nicht eingeloggt ist.
   * @apiError (Redirect) {String} /Xchef/meine_rezepte Wenn die Aktualisierung fehlschlägt.
   */
  private void rezeptUpdate(RoutingContext ctx) {
    var dataToUpdate = ctx.pathParam("element");
    var dataId = ctx.pathParam("rezeptid");
    var query = "UPDATE rezept WHERE rezept_id = ?;";
    var args = new JsonArray(List.of(dataId));
    if(dataToUpdate.equals("typ")){
      var updatedData1 = ctx.request().getFormAttribute("typ1");
      var updatedData2 = ctx.request().getFormAttribute("typ2");
      query = "UPDATE rezepte SET typ1 = " + "'" + updatedData1 + "'" + ", typ2 = " + "'" + updatedData2 + "'" + " WHERE rezept_id = ?;";
    } else {
      var updatedData = ctx.request().getFormAttribute(dataToUpdate);
      query = "UPDATE rezepte SET "  + dataToUpdate + " = " + "'" + updatedData + "'" + " WHERE rezept_id = ?;";
    }

    int userid = ctx.session().get("userid");
    if(userid != 0) {

      System.out.println("QUERY: " + query + " with args: " + args);

      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          ctx.redirect("/rezepte/" + dataId);
        } else {
          ctx.redirect("/Xchef/meine_rezepte");
        }
      });
    } else {
      ctx.redirect("/signIn");
    }
  }
  /**
   * @api {post} /rezepterstellen Neues Rezept erstellen
   * @apiName Rezepterstellen
   * @apiGroup Rezepte
   *
   * @apiDescription Ermöglicht einem eingeloggten Benutzer, ein neues Rezept zu erstellen.
   *
   * @apiParam {String} rezeptname Der Name des Rezepts.
   * @apiParam {String} typ1 Der erste Typ des Rezepts.
   * @apiParam {String} typ2 Der zweite Typ des Rezepts.
   * @apiParam {String} kochzeit Die Kochzeit des Rezepts.
   * @apiParam {String} land Das Land, dem das Rezept zugeordnet ist.
   * @apiParam {String} zutaten Die Zutaten des Rezepts.
   * @apiParam {String} schwierigkeitsgrad Der Schwierigkeitsgrad des Rezepts.
   *
   * @apiSuccess (Redirect) {String} /Xchef/meine_rezepte Leitet zur Seite "Meine Rezepte" weiter, nachdem das Rezept erstellt wurde.
   *
   * @apiError (Error 400) {String} BadRequest Wenn der Benutzer nicht eingeloggt ist.
   */
  private void rezepterstellen(RoutingContext ctx) {
    var userId = ctx.session().get("userid");
    var username = ctx.session().get("username");
    var rezeptname = ctx.request().getFormAttribute("rezeptname");
    var typ1 = ctx.request().getFormAttribute("typ1");
    var typ2 = ctx.request().getFormAttribute("typ2");
    var kochzeit = ctx.request().getFormAttribute("kochzeit");
    var land = ctx.request().getFormAttribute("land");
    var zutaten = ctx.request().getFormAttribute("zutaten");
    var schwierigkeitsgrad = ctx.request().getFormAttribute("schwierigkeitsgrad");

    if(username != null && userId != null) {
      var query = "INSERT INTO rezepte (nutzer_id, rezept_name, land, typ1, typ2, zutaten, kochzeit, schwierigkeitsgrad) VALUES (?, ?, ?, ?, ?, ?, ?, ?);";
      var args = new JsonArray(List.of(userId, rezeptname, land, typ1, typ2, zutaten, kochzeit, schwierigkeitsgrad));
      System.out.println("QUERY: " + query + " with args: " + args);

      jdbcClient.updateWithParams(query, args, res -> {
        if(res.succeeded() && res.result().getUpdated() == 1) {
            ctx.redirect("/Xchef/meine_rezepte");
        } else {
          ctx.redirect("/Xchef/meine_rezepte");
        }
      });
    } else {
      ctx.fail(400);
    }
  }
  /**
   * @api {get} /gastStartseite Gast-Startseite anzeigen
   * @apiName GetGastStartseite
   * @apiGroup Seiten
   *
   * @apiDescription Zeigt die Startseite für Gäste an, die nicht eingeloggt sind. Es werden alle öffentlichen Rezepte angezeigt.
   *
   * @apiSuccess {Object[]} rezeptinfo Liste der Rezepte mit Details (z. B. Name, Bewertung, Kochzeit).
   * @apiSuccess {String} html Die gerenderte HTML-Seite für die Gast-Startseite.
   *
   * @apiError (Error 401) {String} Unauthorized Wenn ein Fehler bei der Datenbankabfrage auftritt.
   */

  private void getGastStartseite(RoutingContext ctx) {
    //int userId = ctx.session().get("userid");
      var query = "SELECT rezept_id, nutzer_id, rezept_name, land, typ1, typ2, bewertung, kochzeit FROM rezepte WHERE nutzer_id > ?;";
      var args = new JsonArray(List.of(0));
      System.out.println("QUERY: " + query + " with args: " + args);
      List<JsonObject> infos = new ArrayList<>();
      jdbcClient.queryWithParams(query, args, res -> {
        if (res.succeeded()) {
          var rows = res.result().getRows();
          for(var row: rows) {
            System.out.println(row);

            int bewertung = row.getInteger("bewertung");
            int[] bewertungs = {4,4,4,4,4};
            for(int i = 1; i <= bewertung ; i++) {
              bewertungs[i - 1] = 3;
            }
            System.out.println(bewertung + ":-- " + bewertungs);
            infos.add( new JsonObject().put("rezept_id", Integer.toString(row.getInteger("rezept_id")))
              .put("nutzer_id", Integer.toString(row.getInteger("nutzer_id")))
              .put("rezept_name", row.getString("rezept_name"))
              .put("land", row.getString("land"))
              .put("typ1", row.getString("typ1"))
              .put("typ2", row.getString("typ2"))
              .put("bewertung", row.getInteger("bewertung"))
              .put("bewertung1", bewertungs[0])
              .put("bewertung2", bewertungs[1])
              .put("bewertung3", bewertungs[2])
              .put("bewertung4", bewertungs[3])
              .put("bewertung5", bewertungs[4])
              .put("kochzeit", row.getString("kochzeit"))
            );
          }
          System.out.println("\n getStarted!!!!!!!!!!!!!!!");
          System.out.println(infos);
          ctx.put("rezeptinfo", infos);
          engine.render(ctx.data(), "templates/gastStartseite.hbs", result -> {
            if (result.succeeded()) {
              ctx.response().putHeader("Content-Type", "text/html").end(result.result());
            } else {
              ctx.fail(500);
            }
          });
        } else {
          ctx.put("title", "Invalid Login Credentials");
          engine.render(ctx.data(), "templates/login.hbs", template -> {
            ctx.response().setStatusCode(401).putHeader("Content-Type", "text/html").end(template.result());
          });
        }
      });
  }
  /**
   * @api {get} /startseite Startseite anzeigen
   * @apiName GetStartseite
   * @apiGroup Seiten
   *
   * @apiDescription Zeigt die Startseite für eingeloggte Benutzer an. Es werden die neuesten oder beliebtesten Rezepte angezeigt.
   *
   * @apiSuccess {String} nutzername Der Benutzername des eingeloggten Benutzers.
   * @apiSuccess {Object[]} rezeptinfo Liste der Rezepte mit Details (z. B. Name, Bewertung, Kochzeit).
   * @apiSuccess {String} html Die gerenderte HTML-Seite für die Startseite.
   *
   * @apiError (Redirect) {String} /registrierung Wenn der Benutzer nicht eingeloggt ist.
   * @apiError (Error 401) {String} Unauthorized Wenn ein Fehler bei der Datenbankabfrage auftritt.
   */
  private void getStartseite(RoutingContext ctx) {
    // No active login, show login form
    int userId = ctx.session().get("userid");
    if(userId != 0) {
      var query = "SELECT rezept_id, nutzer_id, rezept_name, land, typ1, typ2, bewertung, kochzeit FROM rezepte WHERE nutzer_id > ? LIMIT 8;";
      var args = new JsonArray(List.of(0));
      System.out.println("QUERY: " + query + " with args: " + args);
      List<JsonObject> infos = new ArrayList<>();
      jdbcClient.queryWithParams(query, args, res -> {
        if (res.succeeded()) {
          var rows = res.result().getRows();
          for(var row: rows) {
            System.out.println(row);

            int bewertung = row.getInteger("bewertung");
            int[] bewertungs = {4,4,4,4,4};
            for(int i = 1; i <= bewertung ; i++) {
              bewertungs[i - 1] = 3;
            }
            System.out.println(bewertung + ":-- " + bewertungs);
            infos.add( new JsonObject().put("rezept_id", Integer.toString(row.getInteger("rezept_id")))
              .put("nutzer_id", Integer.toString(row.getInteger("nutzer_id")))
              .put("rezept_name", row.getString("rezept_name"))
              .put("land", row.getString("land"))
              .put("typ1", row.getString("typ1"))
              .put("typ2", row.getString("typ2"))
              .put("bewertung", row.getInteger("bewertung"))
              .put("bewertung1", bewertungs[0])
              .put("bewertung2", bewertungs[1])
              .put("bewertung3", bewertungs[2])
              .put("bewertung4", bewertungs[3])
              .put("bewertung5", bewertungs[4])
              .put("kochzeit", row.getString("kochzeit"))
            );
          }
          System.out.println("\n getStarted!!!!!!!!!!!!!!!");
          System.out.println(infos);
          String nutzername = ctx.session().get("username");
          nutzername = nutzername.toUpperCase();
          ctx.put("nutzername", nutzername);
          ctx.put("rezeptinfo", infos);
          engine.render(ctx.data(), "templates/startseite.hbs", result -> {
            if (result.succeeded()) {
              ctx.response().putHeader("Content-Type", "text/html").end(result.result());
            } else {
              ctx.fail(500);
            }
          });
        } else {
          ctx.put("title", "Invalid Login Credentials");
          engine.render(ctx.data(), "templates/login.hbs", template -> {
            ctx.response().setStatusCode(401).putHeader("Content-Type", "text/html").end(template.result());
          });
        }
      });
    } else {
      engine.render(ctx.data(), "templates/registrierung.hbs", template -> {
        ctx.response().setStatusCode(200).putHeader("Content-Type", "text/html").end(template.result());
      });
    }
  }
  /**
   * @api {get} /rezepte/:id Rezeptdetails anzeigen
   * @apiName GetRezept
   * @apiGroup Rezepte
   *
   * @apiDescription Zeigt die Details eines bestimmten Rezepts an, einschließlich Bewertungen, Zutaten und Kochzeit.
   *
   * @apiParam {Integer} id Die eindeutige ID des Rezepts.
   *
   * @apiSuccess {Object} rezeptinf Die Details des Rezepts (z. B. Name, Bewertung, Zutaten).
   * @apiSuccess {Boolean} canUpdate Gibt an, ob der eingeloggte Benutzer das Rezept aktualisieren darf.
   * @apiSuccess {String} html Die gerenderte HTML-Seite für die Rezeptdetails.
   *
   * @apiError (Error 401) {String} Unauthorized Wenn ein Fehler bei der Datenbankabfrage auftritt.
   */
  private void getrezept(RoutingContext ctx) {
    int userId = ctx.session().get("userid");
    int rezeptId = Integer.parseInt(ctx.pathParam("id"));
    var query = "SELECT r.rezept_id, r.nutzer_id, r.rezept_name, r.land, r.typ1, r.typ2, r.zutaten, r.bewertung, r.kochzeit, r.schwierigkeitsgrad, r.erstelldatum, n.nutzername FROM rezepte r JOIN nutzer n ON r.nutzer_id = n.id WHERE rezept_id = ?";
    var args = new JsonArray(List.of(rezeptId));
    var rezept = new JsonObject();
    System.out.println("QUERY: " + query + " with args: " + args);
    jdbcClient.queryWithParams(query, args, res -> {
      if (res.succeeded()) {
        var row = res.result().getRows().getFirst();
          System.out.println(row);

          int bewertung = row.getInteger("bewertung");
          int[] bewertungs = {4,4,4,4,4};
          for(int i = 1; i <= bewertung ; i++) {
            bewertungs[i - 1] = 3;
          }
          System.out.println(bewertung + ":-- " + bewertungs);
        rezept.put("rezept_id", Integer.toString(row.getInteger("rezept_id")))
            .put("nutzer_id", Integer.toString(row.getInteger("nutzer_id")))
            .put("rezept_name", row.getString("rezept_name"))
            .put("nutzername", row.getString("nutzername"))
            .put("land", row.getString("land"))
            .put("typ1", row.getString("typ1"))
            .put("typ2", row.getString("typ2"))
            .put("bewertung", row.getInteger("bewertung"))
            .put("bewertung1", bewertungs[0])
            .put("bewertung2", bewertungs[1])
            .put("bewertung3", bewertungs[2])
            .put("bewertung4", bewertungs[3])
            .put("bewertung5", bewertungs[4])
            .put("kochzeit", row.getString("kochzeit"))
            .put("zutaten", row.getString("zutaten"))
            .put("schwierigkeitsgrad", row.getString("schwierigkeitsgrad"))
            .put("erstelldatum", row.getString("erstelldatum"));

        System.out.println("\n getStarted!!!!!!!!!!!!!!!");
        System.out.println(rezept);
        ctx.put("rezeptinf", rezept);
        if(userId == row.getInteger("nutzer_id")) {
          ctx.put("canUpdate", true);
        } else {
          ctx.put("canUpdate", false);
        }
        getrezeptzusatztparameter(ctx);
      } else {
        ctx.put("title", "Invalid Login Credentials");
        engine.render(ctx.data(), "templates/login.hbs", template -> {
          ctx.response().setStatusCode(401).putHeader("Content-Type", "text/html").end(template.result());
        });
      }
    });
  }
  /**
   * @api {get} /rezepte/:id/zusatzparameter Zusätzliche Rezeptparameter anzeigen
   * @apiName GetRezeptzusatztparameter
   * @apiGroup Rezepte
   *
   * @apiDescription Ruft zusätzliche Informationen zu einem Rezept ab, einschließlich Bewertungen und Kommentare.
   *
   * @apiParam {Integer} id Die eindeutige ID des Rezepts.
   *
   * @apiSuccess {Object[]} bewertunginfos Liste der Bewertungen für das Rezept.
   * @apiSuccess {Object[]} commentinfos Liste der Kommentare für das Rezept.
   * @apiSuccess {String} html Die gerenderte HTML-Seite mit den zusätzlichen Rezeptinformationen.
   *
   * @apiError (Redirect) {String} /Xchef/startseite Wenn ein Fehler bei der Datenbankabfrage auftritt.
   * @apiError (Redirect) {String} /Xchef Wenn ein schwerwiegender Fehler auftritt.
   */
  private void getrezeptzusatztparameter(RoutingContext ctx) {
    int userId = ctx.session().get("userid");
    int rezeptId = Integer.parseInt(ctx.pathParam("id"));
    var bewertungquery = "SELECT bewertung_id, rezept_id, nutzer_id, bewertung FROM bewertung_rezepte WHERE rezept_id = ?";
    var bewertungargs = new JsonArray(List.of(rezeptId));
    System.out.println("bewertungquery: " + bewertungquery + " with args: " + bewertungargs);
    List<JsonObject> bewertunginfos = new ArrayList<>();
    jdbcClient.queryWithParams(bewertungquery, bewertungargs, res -> {
      if (res.succeeded()) {
        var brows = res.result().getRows();
        for(var brow: brows) {
          int rezept_bewertung = brow.getInteger("bewertung");
          int[] rezept_bewertungs = {4,4,4,4,4};
          for(int i = 1; i <= rezept_bewertung ; i++) {
            rezept_bewertungs[i - 1] = 3;
          }

          bewertunginfos.add( new JsonObject().put("rezept_id", Integer.toString(brow.getInteger("rezept_id")))
            .put("nutzer_id", Integer.toString(brow.getInteger("nutzer_id")))
            .put("rezept_name", brow.getString("rezept_name"))
            .put("bewertung", brow.getInteger("bewertung"))
            .put("bewertung1", rezept_bewertungs[0])
            .put("bewertung2", rezept_bewertungs[1])
            .put("bewertung3", rezept_bewertungs[2])
            .put("bewertung4", rezept_bewertungs[3])
            .put("bewertung5", rezept_bewertungs[4])
          );
        }
        System.out.println("bewertunginfos: " + bewertunginfos );
        var commentquery = "SELECT k.kommentar_id, k.rezept_id, k.nutzer_id, k.text, n.nutzername FROM kommentare_rezepte k JOIN nutzer n ON k.nutzer_id = n.id WHERE k.rezept_id = ?";
        var commentargs = new JsonArray(List.of(rezeptId));
        List<JsonObject> commentinfos = new ArrayList<>();
        jdbcClient.queryWithParams(commentquery, commentargs, result -> {
          if (result.succeeded() ) {//&& result.result().getNumRows() > 0
            var krows = result.result().getRows();
            for(var krow: krows) {
              AtomicBoolean bewertet = new AtomicBoolean(false);
              AtomicInteger bewerten = new AtomicInteger();
              bewertunginfos.forEach(n -> {
                if(n.getString("nutzer_id").equals(Integer.toString(krow.getInteger("nutzer_id")))) {
                  bewertet.set(true);
                  bewerten.set(bewertunginfos.indexOf(n));
                };
              });
                String initial = krow.getString("nutzername");
                if(initial.length() > 2) {
                  initial = initial.substring(0, 2).toUpperCase();
                } else {
                  initial = "O";
                }
                boolean canUpdateComment;

                if(userId == krow.getInteger("nutzer_id")) {
                  canUpdateComment = true;
                } else {
                  canUpdateComment = false;
                }

                  commentinfos.add(new JsonObject().put("kommentar_id", Integer.toString(krow.getInteger("kommentar_id")))
                    .put("rezept_id", Integer.toString(krow.getInteger("rezept_id")))
                    .put("nutzer_id", Integer.toString(krow.getInteger("nutzer_id")))
                    .put("nutzername", krow.getString("nutzername"))
                    .put("initial", initial)
                    .put("text", krow.getString("text"))
                    .put("bewertung", bewertet.get()? bewertunginfos.get(bewerten.get()).getInteger("bewertung"): "null")
                    .put("bewertung1", bewertet.get()? bewertunginfos.get(bewerten.get()).getInteger("bewertung1"): "null")
                    .put("bewertung2", bewertet.get()? bewertunginfos.get(bewerten.get()).getInteger("bewertung2"): "null")
                    .put("bewertung3", bewertet.get()? bewertunginfos.get(bewerten.get()).getInteger("bewertung3"): "null")
                    .put("bewertung4", bewertet.get()? bewertunginfos.get(bewerten.get()).getInteger("bewertung4"): "null")
                    .put("bewertung5", bewertet.get()? bewertunginfos.get(bewerten.get()).getInteger("bewertung5"): "null")
                    .put("bewertet", bewertet.get())
                    .put("kommentiert", canUpdateComment)
                  );
            }
            ctx.put("comment", commentinfos);
            engine.render(ctx.data(), "templates/mehr_info.hbs", results -> {
              if (results.succeeded()) {
                ctx.response().putHeader("Content-Type", "text/html").end(results.result());
              } else {
                ctx.fail(500);
              }
            });
          } else {
            ctx.redirect("/Xchef/startseite");
          }
        });
      } else {
        ctx.redirect("/Xchef");
      }
    });
  }

  /**
   * @api {get} /meine_rezepte Meine Rezepte anzeigen
   * @apiName GetMeineRezepte
   * @apiGroup Rezepte
   *
   * @apiDescription Zeigt die Rezepte des eingeloggten Benutzers an.
   *
   * @apiSuccess {Object[]} rezeptinfos Liste der Rezepte mit Details (z. B. Name, Bewertung, Kochzeit).
   * @apiSuccess {String} html Die gerenderte HTML-Seite für "Meine Rezepte".
   *
   * @apiError (Redirect) {String} /registrierung Wenn der Benutzer nicht eingeloggt ist.
   * @apiError (Error 401) {String} Unauthorized Wenn ein Fehler bei der Datenbankabfrage auftritt.
   */
  private void getmeinerezepte(RoutingContext ctx) {
    // No active login, show login form
    int userId = ctx.session().get("userid");
    if(userId != 0) {
      var query = "SELECT rezept_id, nutzer_id, rezept_name, land, typ1, typ2, bewertung, kochzeit FROM rezepte WHERE nutzer_id = ? LIMIT 8;";
      var args = new JsonArray(List.of(userId));
      System.out.println("QUERY: " + query + " with args: " + args);
      List<JsonObject> rezeptinfos = new ArrayList<>();
      jdbcClient.queryWithParams(query, args, res -> {
        if (res.succeeded()) {
          var rows = res.result().getRows();
          for(var row: rows) {
            System.out.println(row);

            int bewertung = row.getInteger("bewertung");
            boolean bewertet = false;
            int[] bewertungs = {4,4,4,4,4};
            if(bewertung > 0) {
              bewertet = true;
              for(int i = 1; i <= bewertung ; i++) {
                bewertungs[i - 1] = 3;
              }
            }
            System.out.println(bewertung + ":-- " + bewertungs);
            rezeptinfos.add( new JsonObject().put("rezept_id", Integer.toString(row.getInteger("rezept_id")))
              .put("nutzer_id", Integer.toString(row.getInteger("nutzer_id")))
              .put("rezept_name", row.getString("rezept_name"))
              .put("land", row.getString("land"))
              .put("typ1", row.getString("typ1"))
              .put("typ2", row.getString("typ2"))
              .put("bewertung", row.getInteger("bewertung"))
              .put("bewertung1", bewertungs[0])
              .put("bewertung2", bewertungs[1])
              .put("bewertung3", bewertungs[2])
              .put("bewertung4", bewertungs[3])
              .put("bewertung5", bewertungs[4])
              .put("kochzeit", row.getString("kochzeit"))
              .put("bewertet", bewertet)
            );
          }
          System.out.println("\n getStarted!!!!!!!!!!!!!!!");
          System.out.println(rezeptinfos);
          String nutzername = ctx.session().get("username");
          nutzername = nutzername.toUpperCase();
          ctx.put("nutzername", nutzername);
          ctx.put("rezeptinfos", rezeptinfos);
          engine.render(ctx.data(), "templates/meine_rezepte.hbs", result -> {
            if (result.succeeded()) {
              ctx.response().putHeader("Content-Type", "text/html").end(result.result());
            } else {
              ctx.fail(500);
            }
          });
        } else {
          ctx.put("title", "Invalid Login Credentials");
          engine.render(ctx.data(), "templates/login.hbs", template -> {
            ctx.response().setStatusCode(401).putHeader("Content-Type", "text/html").end(template.result());
          });
        }
      });
    } else {
      engine.render(ctx.data(), "templates/registrierung.hbs", template -> {
        ctx.response().setStatusCode(200).putHeader("Content-Type", "text/html").end(template.result());
      });
    }
  }
  /**
   * @api {get} /profil Profil anzeigen
   * @apiName GetProfil
   * @apiGroup Benutzer
   *
   * @apiDescription Zeigt die Profilinformationen des eingeloggten Benutzers an.
   *
   * @apiSuccess {Object[]} userinfo Liste der Profilinformationen (z. B. Vorname, Nachname, E-Mail).
   * @apiSuccess {String} html Die gerenderte HTML-Seite für das Profil.
   *
   * @apiError (Redirect) {String} /startseite Wenn der Benutzer nicht eingeloggt ist.
   * @apiError (Error 401) {String} Unauthorized Wenn ein Fehler bei der Datenbankabfrage auftritt.
   */

  private void getProfil(RoutingContext ctx) {
    int userId = ctx.session().get("userid");;
    if(userId != 0) {
      var query = "SELECT id, vorname, nachname, nutzername, email, anmeldedatum FROM nutzer WHERE id = ?;";
      var args = new JsonArray(List.of(userId));
      System.out.println("QUERY: " + query + " with args: " + args);
      JsonObject userinfo = new JsonObject();
      jdbcClient.queryWithParams(query, args, res -> {
        if (res.succeeded() && res.result().getNumRows() == 1) {
          var row = res.result().getRows().getFirst();
          System.out.println(row);
          userinfo.put("id", Integer.toString(row.getInteger("id")))
            .put("vorname", row.getString("vorname"))
            .put("nachname", row.getString("nachname"))
            .put("nutzername", row.getString("nutzername"))
            .put("email", row.getString("email"))
            .put("anmeldedatum", row.getString("anmeldedatum"));
          System.out.println("\n getProfil!!!!!!!!!!!!!!!");
          renderProfilePage(ctx, userinfo);
        } else {
          ctx.put("title", "Invalid Login Credentials");
          engine.render(ctx.data(), "templates/startseite.hbs", template -> {
            ctx.response().setStatusCode(401).putHeader("Content-Type", "text/html").end(template.result());
          });
        }
      });
    } else {
      engine.render(ctx.data(), "templates/startseite.hbs", template -> {
        ctx.response().setStatusCode(200).putHeader("Content-Type", "text/html").end(template.result());
      });
    }
  }
  /**
   * @apiPrivate
   * @apiDescription Rendert die Profilseite mit den Benutzerdaten.
   *
   * @apiParam {RoutingContext} ctx Der Routing-Kontext.
   * @apiParam {JsonObject} user Die Benutzerdaten, die auf der Profilseite angezeigt werden sollen.
   *
   * @apiSuccess {Object[]} userinfo Liste der Profilinformationen (z. B. Vorname, Nachname, E-Mail).
   * @apiSuccess {String} html Die gerenderte HTML-Seite für das Profil.
   *
   * @apiError (Error 500) {String} InternalServerError Wenn das Rendern der Seite fehlschlägt.
   */
  private void renderProfilePage(RoutingContext ctx, JsonObject user) {
    ctx.put("userinfo", List.of(
      new JsonObject().put("label", "Vorname").put("wert", user.getString("vorname")).put("editierbar", true).put("name", "vorname"),
      new JsonObject().put("label", "Nachname").put("wert", user.getString("nachname").toUpperCase()).put("editierbar", true).put("name", "nachname"),
      new JsonObject().put("label", "Nutzername").put("wert", user.getString("nutzername")).put("editierbar", true).put("name", "nutzername"),
      new JsonObject().put("label", "E-Mail").put("wert", user.getString("email")).put("editierbar", true).put("name", "email"),
      new JsonObject().put("label", "Registriert seit").put("wert", user.getString("anmeldedatum")).put("editierbar", false).put("name", "anmeldeDatum")
    ));

    ctx.put("userid",
      new JsonObject().put("id", user.getString("id"))
    );

    System.out.println("renderProfilePage!!!!!!!!!!!!!!!");
    engine.render(ctx.data(), "templates/profil.hbs", res -> {
      if (res.succeeded()) {
        ctx.response().putHeader("Content-Type", "text/html").end(res.result());
      } else {
        ctx.fail(500);
      }
    });
  }
  /**
   * @api {get} /registrierung Registrierungsseite anzeigen
   * @apiName Register
   * @apiGroup Benutzer
   *
   * @apiDescription Zeigt die Registrierungsseite an.
   *
   * @apiSuccess {String} html Die gerenderte HTML-Seite für die Registrierung.
   */
  private void register(RoutingContext ctx) {
      engine.render(ctx.data(), "templates/registrierung.hbs", template -> {
        ctx.response().setStatusCode(200).putHeader("Content-Type", "text/html").end(template.result());
      });
  }
  /**
   * @api {put} /profil/update/:name Benutzerdaten aktualisieren
   * @apiName UserUpdate
   * @apiGroup Benutzer
   *
   * @apiDescription Aktualisiert die Profilinformationen des eingeloggten Benutzers.
   *
   * @apiParam {String} name Der Name des zu aktualisierenden Felds (z. B. "vorname", "nachname").
   * @apiParam {String} updatedData Der neue Wert für das Feld.
   *
   * @apiSuccess (Redirect) {String} /profil Leitet zur Profilseite weiter, nachdem die Aktualisierung erfolgreich war.
   *
   * @apiError (Redirect) {String} /profil Wenn ein Fehler auftritt.
   */
  private void userUpdate(RoutingContext ctx) {
    var dataToUpdate = ctx.pathParam("name");
    var updatedData = ctx.request().getFormAttribute(dataToUpdate);
    int userid = ctx.session().get("userid");

    if(userid != 0 && updatedData != null) {
      var query = "UPDATE nutzer SET "  + dataToUpdate + " = " + "'" + updatedData + "'" + " WHERE id = ?;";
      var args = new JsonArray(List.of(userid));
      System.out.println("QUERY: " + query + " with args: " + args);

      jdbcClient.updateWithParams(query, args, res -> {
        if (res.succeeded()) {
          ctx.redirect("/profil");
        } else {
          ctx.redirect("/profil");}
      });
    } else {
      ctx.redirect("/profil");
    }
  }
  /**
   * @api {post} /signIn Benutzer anmelden
   * @apiName SignIn
   * @apiGroup Benutzer
   *
   * @apiDescription Ermöglicht einem Benutzer, sich anzumelden.
   *
   * @apiParam {String} username Der Benutzername.
   * @apiParam {String} password Das Passwort.
   *
   * @apiSuccess (Redirect) {String} /Xchef/startseite Leitet zur Startseite weiter, nachdem die Anmeldung erfolgreich war.
   *
   * @apiError (Redirect) {String} /signIn Wenn die Anmeldung fehlschlägt.
   * @apiError (Redirect) {String} /signUp Wenn Benutzername oder Passwort fehlen.
   */
  private void signIn(RoutingContext ctx) {
    var username = ctx.request().getFormAttribute("username");
    var password = ctx.request().getFormAttribute("password");

    if(username != null && password != null) {
      var query = "SELECT id, nutzername FROM nutzer WHERE nutzername = ? AND passwort = ?;";
      var args = new JsonArray(List.of(username, password));
      System.out.println("QUERY: " + query + " with args: " + args);

      jdbcClient.queryWithParams(query, args, res -> {
        if (res.succeeded() && res.result().getNumRows() == 1) {
          var row = res.result().getRows().getFirst();
          System.out.println(row);
          ctx.session().put("username", row.getString("nutzername"));
          ctx.session().put("userid", row.getInteger("id"));
          ctx.redirect("/Xchef/startseite");
        } else {
          ctx.redirect("/signIn");
        }
      });
    } else {
      ctx.redirect("/signUp");
    }
  }
  /**
   * @api {post} /signUp Benutzer registrieren
   * @apiName SignUp
   * @apiGroup Benutzer
   *
   * @apiDescription Ermöglicht einem Benutzer, sich zu registrieren.
   *
   * @apiParam {String} vorname Der Vorname des Benutzers.
   * @apiParam {String} nachname Der Nachname des Benutzers.
   * @apiParam {String} nutzername Der Benutzername.
   * @apiParam {String} email Die E-Mail-Adresse des Benutzers.
   * @apiParam {String} password Das Passwort.
   *
   * @apiSuccess (Redirect) {String} /login Leitet zur Login-Seite weiter, nachdem die Registrierung erfolgreich war.
   *
   * @apiError (Error 400) {String} BadRequest Wenn Benutzername oder Passwort fehlen.
   * @apiError (Error 500) {String} InternalServerError Wenn die Registrierung fehlschlägt.
   */
  private void signUp(RoutingContext ctx) {
    var vorname = ctx.request().getFormAttribute("vorname");
    var nachname = ctx.request().getFormAttribute("nachname");
    var nutzername = ctx.request().getFormAttribute("nutzername");
    var email = ctx.request().getFormAttribute("email");
    var password = ctx.request().getFormAttribute("password");

    if(nutzername != null && password != null) {
      var query = "INSERT INTO nutzer (vorname, nachname, nutzername, email, passwort) VALUES (?, ?, ?, ?, ?);";
      var args = new JsonArray(List.of(vorname, nachname, nutzername, email, password));
      System.out.println("QUERY: " + query + " with args: " + args);

      jdbcClient.updateWithParams(query, args, res -> {
        queryResponse(ctx, "INSERT INTO", res);
      });
    } else {
      ctx.fail(400);
    }
  }
  /**
   * @apiPrivate
   * @apiDescription Hilfsmethode zur Verarbeitung der Datenbankantwort nach einer Abfrage.
   *
   * @apiParam {RoutingContext} ctx Der Routing-Kontext.
   * @apiParam {String} queryType Der Typ der Abfrage (z. B. "INSERT INTO").
   * @apiParam {AsyncResult<UpdateResult>} res Das Ergebnis der Datenbankabfrage.
   *
   * @apiSuccess (Redirect) {String} /login Leitet zur Login-Seite weiter, wenn die Abfrage erfolgreich war.
   * @apiError (Error 500) {String} InternalServerError Wenn die Abfrage fehlschlägt.
   */
  private void queryResponse(RoutingContext ctx, String queryType, AsyncResult<UpdateResult> res) {
    if(res.succeeded() && res.result().getUpdated() == 1) {
      ctx.put("title", queryType +" successful");
      engine.render(ctx.data(), "templates/login.hbs", template -> {
        ctx.response().setStatusCode(200).putHeader("Content-Type", "text/html").end(template.result());
      });
    } else {
      ctx.put("title", "Problem with "+ queryType);
      ctx.put("text", res.cause().getMessage());
      engine.render(ctx.data(), "templates/registrierung.hbs", template -> {
        ctx.response().setStatusCode(500).putHeader("Content-Type", "text/html").end(template.result());
      });
    }
  }
}

