package ma.campus;

import javafx.application.Application;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Ellipse;
import javafx.animation.TranslateTransition;
import javafx.util.Duration;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import ma.campus.Model.*;

public class Main extends Application {
 private final Repository repo = System.getenv("CAMPUS_SERVER_HOST")==null
  ? new Repository(new Db())
  : new RemoteRepository(System.getenv("CAMPUS_SERVER_HOST"),Integer.parseInt(System.getenv().getOrDefault("CAMPUS_SERVER_PORT","5051")));
 private List<Utilisateur> users=List.of();
 private List<Ressource> resources=List.of();
 private List<Reservation> reservations=List.of();
 private final ComboBox<Utilisateur> profile=new ComboBox<>();
 private final VBox sidebar=new VBox(9), content=new VBox(20);
 private final BorderPane root=new BorderPane();
 private final Label breadcrumb=new Label(), notice=new Label();
 private final DatePicker day=new DatePicker(LocalDate.now()), formDay=new DatePicker(LocalDate.now().plusDays(1));
 private final ComboBox<String> period=new ComboBox<>();
 private final ComboBox<Type> type=new ComboBox<>();
 private final ComboBox<Ressource> chosen=new ComboBox<>();
 private final TextField capacity=new TextField("1"), start=new TextField("09:00"), end=new TextField("10:00");
 private final TextArea motif=new TextArea();
 private final TableView<Reservation> table=new TableView<>();
 private final TableView<Ressource> results=new TableView<>();
 private final Map<String,Button> nav=new LinkedHashMap<>();
 private String page="planning";
 private boolean loading;
 private Stage stage;

 private int uid(){if(profile.getValue()==null)throw new IllegalArgumentException("Choisir un profil");return profile.getValue().id();}
 private Role role(){return profile.getValue()==null?Role.DEMANDEUR:profile.getValue().role();}
 private void run(Runnable action){
  try{action.run();}catch(Exception e){notifyUser(e.getMessage()==null?"Opération impossible":e.getMessage(),true);}
 }
 private void notifyUser(String text,boolean error){
  notice.setText(text);notice.getStyleClass().removeAll("success","error");
  notice.getStyleClass().add(error?"error":"success");
  notice.setVisible(true);notice.setManaged(true);
 }
 private Button button(String text,Runnable action){
  var b=new Button(text);b.setOnAction(e->run(action));return b;
 }
 private Button secondary(String text,Runnable action){
  var b=button(text,action);b.getStyleClass().add("secondary");return b;
 }
 private VBox box(Node... nodes){return new VBox(12,nodes);}
 private HBox row(Node... nodes){var h=new HBox(10,nodes);h.setAlignment(Pos.CENTER_LEFT);return h;}
 private VBox card(Node... nodes){var b=box(nodes);b.getStyleClass().add("card");return b;}
 private Label label(String text,String style){var l=new Label(text);l.getStyleClass().add(style);return l;}
 private VBox field(String title,Node input){return new VBox(5,label(title,"field-label"),input);}
 private String resourceName(int id){return resources.stream().filter(r->r.id()==id).map(Ressource::nom).findFirst().orElse("#"+id);}
 private String userName(int id){return users.stream().filter(u->u.id()==id).map(Utilisateur::nom).findFirst().orElse("#"+id);}
 private LocalDateTime at(TextField time){return formDay.getValue().atTime(LocalTime.parse(time.getText().trim()));}
 private <T> void column(TableView<T> t,String title,Function<T,String> value,int width){
  var col=new TableColumn<T,String>(title);
  col.setCellValueFactory(v->new ReadOnlyStringWrapper(value.apply(v.getValue())));
  col.setPrefWidth(width);t.getColumns().add(col);
 }
 private void reload(){
  Integer old=profile.getValue()==null?null:profile.getValue().id();
  var newUsers=repo.users();var newResources=repo.resources();var newReservations=repo.reservations();
  users=newUsers;resources=newResources;reservations=newReservations;
  loading=true;
  try{
   profile.setItems(FXCollections.observableArrayList(users));
   profile.setValue(users.stream().filter(u->Objects.equals(u.id(),old)).findFirst().orElse(users.isEmpty()?null:users.getFirst()));
  }finally{loading=false;}
  chosen.setItems(FXCollections.observableArrayList(resources));
  if(!resources.isEmpty())chosen.setValue(resources.getFirst());
  results.setItems(FXCollections.observableArrayList(resources));
  refreshNav();showPage(page);
 }
 private void refreshNav(){
  sidebar.getChildren().clear();nav.clear();
  var mark=label("◈","brand-mark");
  var brand=box(label("Campus","brand"),label("Resource workspace","brand-caption"));
  brand.setSpacing(0);
  var brandRow=row(mark,brand);brandRow.setPadding(new Insets(0,0,28,0));
  sidebar.getChildren().addAll(brandRow,label("ESPACE DE TRAVAIL","eyebrow"));
  addNav("planning",role()==Role.DEMANDEUR?"Mes demandes":role()==Role.GESTIONNAIRE?"Validation":"Planning");
  if(role()==Role.DEMANDEUR)addNav("search","Rechercher");
  if(role()==Role.ADMIN)addNav("admin","Administration");
  var spacer=new Region();VBox.setVgrow(spacer,Priority.ALWAYS);
  sidebar.getChildren().addAll(spacer,label("●  Campus universitaire","eyebrow"));
 }
 private void addNav(String key,String title){
  var b=secondary(title,()->showPage(key));b.setMaxWidth(Double.MAX_VALUE);b.setAlignment(Pos.CENTER_LEFT);
  nav.put(key,b);sidebar.getChildren().add(b);
 }
 private void showPage(String key){
  if((key.equals("admin")&&role()!=Role.ADMIN)||(key.equals("search")&&role()!=Role.DEMANDEUR))key="planning";
  page=key;content.getChildren().clear();
  nav.forEach((k,b)->{b.getStyleClass().remove("selected-nav");if(k.equals(page))b.getStyleClass().add("selected-nav");});
  breadcrumb.setText("Espace campus  /  "+(nav.containsKey(key)?nav.get(key).getText():"Planning"));
  switch(key){case "search"->searchPage();case "admin"->adminPage();default->planningPage();}
 }
 private void hero(String title,String subtitle){
  var art=campusArt();
  var copy=box(label("●  ESPACE CAMPUS","eyebrow"),label(title,"hero-title"),label(subtitle,"muted"));
  var h=row(copy,art);h.getStyleClass().add("hero");HBox.setHgrow(copy,Priority.ALWAYS);
  content.getChildren().add(h);
 }
 private Pane campusArt(){
  var art=new Pane();art.setPrefSize(210,118);art.setMinSize(160,118);
  var ring=new Ellipse(105,68,92,40);ring.setFill(Color.TRANSPARENT);
  ring.setStroke(Color.web("#b2c1ff"));ring.getStrokeDashArray().addAll(3.0,5.0);
  art.getChildren().add(ring);
  var city=new Pane();
  city.getChildren().add(poly("#273f9e","#a9baff",12,89,105,64,197,89,105,113));
  tower(city,35,54,34,35);tower(city,79,25,45,59);tower(city,139,52,31,34);
  art.getChildren().add(city);
  var floatUp=new TranslateTransition(Duration.seconds(3),city);
  floatUp.setFromY(0);floatUp.setToY(-3);floatUp.setAutoReverse(true);floatUp.setCycleCount(TranslateTransition.INDEFINITE);floatUp.play();
  city.sceneProperty().addListener((o,a,b)->{if(b==null)floatUp.stop();});
  return art;
 }
 private Polygon poly(String fill,String stroke,double... points){
  var p=new Polygon(points);p.setFill(Color.web(fill));p.setStroke(Color.web(stroke));p.setStrokeWidth(1);return p;
 }
 private void tower(Pane p,double x,double y,double w,double h){
  double d=15;
  p.getChildren().addAll(poly("#6079e8","#dbe1ff",x,y,x+w,y-9,x+w,y+h-9,x,y+h),
   poly("#253b9b","#b2c1ff",x+w,y-9,x+w+d,y-2,x+w+d,y+h-2,x+w,y+h-9),
   poly("#ffd166","#ffe4a0",x,y,x+d,y+7,x+w+d,y-2,x+w,y-9));
  for(int i=0;i<Math.max(2,(int)(h/11));i++){
   double yy=y+7+i*10;
   p.getChildren().add(poly("#dbe1ff","#dbe1ff",x+5,yy,x+w-5,yy-7,x+w-5,yy-4,x+5,yy+3));
  }
 }
 private LocalDate firstDay(){
  var d=day.getValue()==null?LocalDate.now():day.getValue();
  return "Semaine".equals(period.getValue())?d.minusDays(d.getDayOfWeek().getValue()-1):d;
 }
 private List<Reservation> visible(){
  var a=firstDay().atStartOfDay();var b=a.plusDays("Semaine".equals(period.getValue())?7:1);
  return reservations.stream().filter(r->r.debut().isBefore(b)&&r.fin().isAfter(a))
   .filter(r->role()!=Role.DEMANDEUR||(profile.getValue()!=null&&r.utilisateurId()==uid()))
   .sorted(Comparator.comparing(Reservation::debut)).toList();
 }
 private void refreshTable(){table.setItems(FXCollections.observableArrayList(visible()));}
 private VBox metric(String name,String value){var b=card(label(name,"eyebrow"),label(value,"metric"));HBox.setHgrow(b,Priority.ALWAYS);return b;}
 private void planningPage(){
  hero(role()==Role.GESTIONNAIRE?"Validation des demandes":"Le campus, organisé.",
   role()==Role.DEMANDEUR?"Consultez vos demandes et suivez leur statut.":"Consultez le planning et gérez les réservations.");
  var list=visible();long confirmed=list.stream().filter(r->r.statut()==Statut.CONFIRMEE).count();
  var metrics=row(metric("RESSOURCES",""+resources.size()),metric("CONFIRMÉES",""+confirmed),metric("EN ATTENTE",""+list.stream().filter(r->r.statut()==Statut.EN_ATTENTE).count()));
  content.getChildren().add(metrics);
  var controls=row(field("Date",day),field("Période",period),secondary("Exporter CSV",this::export));
  var actions=row();
  if(role()!=Role.DEMANDEUR)actions.getChildren().addAll(button("Approuver",()->change(Statut.CONFIRMEE)),secondary("Refuser",()->change(Statut.REFUSEE)));
  actions.getChildren().add(secondary("Annuler",()->change(Statut.ANNULEE)));
  if(role()==Role.DEMANDEUR)actions.getChildren().add(secondary("Modifier",this::edit));
  content.getChildren().add(card(label("CALENDRIER","eyebrow"),label("Planning des réservations","section-title"),controls,table,actions));
  refreshTable();
 }
 private Reservation selected(){
  var r=table.getSelectionModel().getSelectedItem();
  if(r==null)throw new IllegalArgumentException("Sélectionner une réservation");return r;
 }
 private void change(Statut s){repo.change(uid(),selected().id(),s);reload();notifyUser("Statut mis à jour.",false);}
 private String ask(String title,String initial){
  var d=new TextInputDialog(initial);d.setHeaderText(title);
  return d.showAndWait().orElseThrow(()->new IllegalArgumentException("Opération annulée"));
 }
 private void edit(){
  var r=selected();
  var a=LocalDateTime.parse(ask("Début (AAAA-MM-JJTHH:mm)",r.debut().toString()));
  var b=LocalDateTime.parse(ask("Fin (AAAA-MM-JJTHH:mm)",r.fin().toString()));
  repo.edit(uid(),r.id(),a,b,ask("Motif",r.motif()));reload();notifyUser("Demande modifiée.",false);
 }
 private void search(){
  var found=repo.search(type.getValue(),Integer.parseInt(capacity.getText()),at(start),at(end));
  results.setItems(FXCollections.observableArrayList(found));
  chosen.setItems(FXCollections.observableArrayList(found));
  if(!found.isEmpty())chosen.setValue(found.getFirst());
  notifyUser(found.size()+" ressource(s) disponible(s).",false);
 }
 private void searchPage(){
  hero("Rechercher une ressource","Trouvez un espace disponible pour votre prochain créneau.");
  content.getChildren().add(card(label("Critères de recherche","section-title"),
   row(field("Date",formDay),field("Début",start),field("Fin",end)),
   row(field("Type",type),field("Capacité",capacity),button("Rechercher",this::search)),results));
  content.getChildren().add(card(label("Nouvelle demande","section-title"),field("Ressource",chosen),field("Motif",motif),
   button("Soumettre la demande",()->{
    if(chosen.getValue()==null)throw new IllegalArgumentException("Choisir une ressource");
    repo.request(uid(),chosen.getValue().id(),at(start),at(end),motif.getText());
    day.setValue(formDay.getValue());reload();showPage("planning");notifyUser("Demande soumise.",false);
   })));
 }
 private void adminPage(){
  hero("Administration","Gérez les ressources et les règles de réservation.");
  var select=new ComboBox<Ressource>(FXCollections.observableArrayList(resources));
  if(!resources.isEmpty())select.setValue(resources.getFirst());
  content.getChildren().add(card(label("Ressources","section-title"),field("Ressource",select),
   row(button("Ajouter",()->{
    var name=ask("Nom","");var t=Type.valueOf(ask("Type : SALLE, LABORATOIRE, MATERIEL","SALLE"));
    int cap=Integer.parseInt(ask("Capacité","20"));var loc=ask("Localisation","");
    repo.saveResource(uid(),new Ressource(0,name,t,cap,loc,Etat.DISPONIBLE));reload();
   }),secondary("Modifier",()->{
    var r=select.getValue();if(r==null)throw new IllegalArgumentException("Sélectionner une ressource");
    repo.saveResource(uid(),new Ressource(r.id(),ask("Nom",r.nom()),r.type(),Integer.parseInt(ask("Capacité",""+r.capacite())),ask("Localisation",r.localisation()),Etat.valueOf(ask("État",r.etat().name()))));reload();
   }),secondary("Importer CSV",()->{
    var f=file(false);if(f!=null)try{repo.importResources(uid(),Csv.resources(f.toPath()));reload();}catch(java.io.IOException e){throw new IllegalStateException(e);}
   }))));
  content.getChildren().add(card(label("Règles et équipements","section-title"),
   button("Définir les règles",()->{var r=repo.rules();repo.rules(uid(),Integer.parseInt(ask("Durée maximale (min)",""+r.dureeMaxMinutes())),Integer.parseInt(ask("Délai minimal (min)",""+r.delaiMinMinutes())));notifyUser("Règles enregistrées.",false);}),
   secondary("Ajouter un équipement",()->{var r=select.getValue();if(r==null)throw new IllegalArgumentException("Sélectionner une ressource");repo.equipment(uid(),r.id(),ask("Désignation",""),Integer.parseInt(ask("Quantité","1")));notifyUser("Équipement ajouté.",false);}),
   secondary("Bloquer un créneau",()->{var r=select.getValue();if(r==null)throw new IllegalArgumentException("Sélectionner une ressource");
    var a=LocalDateTime.parse(ask("Début (AAAA-MM-JJTHH:mm)",LocalDateTime.now().withSecond(0).withNano(0).toString()));
    var b=LocalDateTime.parse(ask("Fin (AAAA-MM-JJTHH:mm)",a.plusHours(1).toString()));
    repo.block(uid(),r.id(),a,b,ask("Motif","Maintenance"));notifyUser("Créneau bloqué.",false);
   })));
 }
 private java.io.File file(boolean save){
  var c=new FileChooser();c.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV","*.csv"));
  return save?c.showSaveDialog(stage):c.showOpenDialog(stage);
 }
 private void export(){var f=file(true);if(f!=null)try{Csv.export(f.toPath(),visible());notifyUser("CSV exporté.",false);}catch(java.io.IOException e){throw new IllegalStateException(e);}}
 @Override public void start(Stage stage){
  this.stage=stage;stage.setTitle("Campus · Espace universitaire");
  sidebar.getStyleClass().add("sidebar");sidebar.setPrefWidth(220);sidebar.setPadding(new Insets(26,16,20,16));
  var top=new HBox(12,breadcrumb,new Region(),field("Profil de démonstration",profile));
  HBox.setHgrow(top.getChildren().get(1),Priority.ALWAYS);top.setAlignment(Pos.CENTER_LEFT);top.getStyleClass().add("topbar");
  var body=box(top,notice,content);body.setPadding(new Insets(20,28,30,28));
  var scroll=new ScrollPane(body);scroll.setFitToWidth(true);scroll.getStyleClass().add("workspace");
  root.setLeft(sidebar);root.setCenter(scroll);
  notice.setVisible(false);notice.setManaged(false);
  period.getItems().setAll("Journée","Semaine");period.setValue("Journée");
  type.getItems().setAll(Type.values());type.setPromptText("Tous les types");
  capacity.setPrefWidth(90);start.setPrefWidth(85);end.setPrefWidth(85);motif.setPrefRowCount(3);
  column(table,"Ressource",r->resourceName(r.ressourceId()),145);
  column(table,"Demandeur",r->userName(r.utilisateurId()),140);
  var fmt=DateTimeFormatter.ofPattern("dd/MM HH:mm");
  column(table,"Début",r->r.debut().format(fmt),110);column(table,"Fin",r->r.fin().format(fmt),110);
  column(table,"Motif",Reservation::motif,160);column(table,"Statut",r->r.statut().name(),110);
  table.setPrefHeight(250);
  column(results,"Nom",Ressource::nom,170);column(results,"Type",r->r.type().name(),120);
  column(results,"Capacité",r->""+r.capacite(),85);column(results,"Localisation",Ressource::localisation,150);
  results.setPrefHeight(150);
  results.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{if(b!=null)chosen.setValue(b);});
  day.valueProperty().addListener((o,a,b)->{if(!loading&&page.equals("planning"))showPage("planning");});
  period.valueProperty().addListener((o,a,b)->{if(!loading&&page.equals("planning"))showPage("planning");});
  profile.valueProperty().addListener((o,a,b)->{if(!loading&&b!=null){page=b.role()==Role.ADMIN?"admin":"planning";refreshNav();showPage(page);}});
  var scene=new Scene(root,1180,760);
  scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/campus.css")).toExternalForm());
  stage.setScene(scene);stage.show();refreshNav();
  run(this::reload);
 }
 public static void main(String[] args){launch(args);}
}
