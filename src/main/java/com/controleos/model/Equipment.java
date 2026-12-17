package com.controleos.model;

/** Datas são milissegundos desde epoch (mesmo formato do banco do app Python). */
public class Equipment {
    private long id;
    private long idClient;
    private String brand = "";
    private String model = "";
    private String serial = "";
    private String defectForRepair = "";
    private double price;
    private String obs = "";
    private String description = "";
    private boolean autorizado;
    private boolean devolucao;
    private boolean pronto;
    private boolean entregue;
    private boolean garantia;
    private boolean departureWarranty;
    private Long entryDate;
    private Long departureDate;
    private Long entryEquipmentWarranty;
    private Long departureEquipmentWarranty;
    /** Usuário que marcou a entrega (gravado junto com a data de saída). */
    private Long idUserDelivered;
    private String userDeliveredLogin;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getIdClient() { return idClient; }
    public void setIdClient(long idClient) { this.idClient = idClient; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getSerial() { return serial; }
    public void setSerial(String serial) { this.serial = serial; }

    public String getDefectForRepair() { return defectForRepair; }
    public void setDefectForRepair(String defectForRepair) { this.defectForRepair = defectForRepair; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public String getObs() { return obs; }
    public void setObs(String obs) { this.obs = obs; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isAutorizado() { return autorizado; }
    public void setAutorizado(boolean autorizado) { this.autorizado = autorizado; }

    public boolean isDevolucao() { return devolucao; }
    public void setDevolucao(boolean devolucao) { this.devolucao = devolucao; }

    public boolean isPronto() { return pronto; }
    public void setPronto(boolean pronto) { this.pronto = pronto; }

    public boolean isEntregue() { return entregue; }
    public void setEntregue(boolean entregue) { this.entregue = entregue; }

    public boolean isGarantia() { return garantia; }
    public void setGarantia(boolean garantia) { this.garantia = garantia; }

    public boolean isDepartureWarranty() { return departureWarranty; }
    public void setDepartureWarranty(boolean departureWarranty) { this.departureWarranty = departureWarranty; }

    public Long getEntryDate() { return entryDate; }
    public void setEntryDate(Long entryDate) { this.entryDate = entryDate; }

    public Long getDepartureDate() { return departureDate; }
    public void setDepartureDate(Long departureDate) { this.departureDate = departureDate; }

    public Long getEntryEquipmentWarranty() { return entryEquipmentWarranty; }
    public void setEntryEquipmentWarranty(Long v) { this.entryEquipmentWarranty = v; }

    public Long getDepartureEquipmentWarranty() { return departureEquipmentWarranty; }
    public void setDepartureEquipmentWarranty(Long v) { this.departureEquipmentWarranty = v; }

    public Long getIdUserDelivered() { return idUserDelivered; }
    public void setIdUserDelivered(Long idUserDelivered) { this.idUserDelivered = idUserDelivered; }

    /** Login de quem entregou, vindo do JOIN com users (só leitura). */
    public String getUserDeliveredLogin() { return userDeliveredLogin; }
    public void setUserDeliveredLogin(String userDeliveredLogin) { this.userDeliveredLogin = userDeliveredLogin; }

    /** Copia as datas e o usuário da entrega gerados pelo banco (após create/update). */
    public void copyDatesFrom(Equipment other) {
        this.entryDate = other.entryDate;
        this.departureDate = other.departureDate;
        this.entryEquipmentWarranty = other.entryEquipmentWarranty;
        this.departureEquipmentWarranty = other.departureEquipmentWarranty;
        this.idUserDelivered = other.idUserDelivered;
        this.userDeliveredLogin = other.userDeliveredLogin;
    }

    @Override
    public String toString() {
        return "Id: " + id + ", Brand: " + brand + ", Model = " + model;
    }
}
