document.querySelectorAll(".category-toggle").forEach(button => {
    button.addEventListener("click", function () {
        const categoryItem=this.closest(".category-item");
        categoryItem.classList.toggle("active");
    });
});

let selectedFacilityId=null;
let hoveredFacilityId=null;
const facilityButtons=document.querySelectorAll(".sidebar-facility-button");
const facilityCards=document.querySelectorAll(".facility-card");

function updateFacilityHighlight() {
    const activeId=hoveredFacilityId || selectedFacilityId;
    facilityCards.forEach(card => {
        if (activeId && card.dataset.facilityId !== activeId) {
            card.classList.add("dimmed");
        } else {
            card.classList.remove("dimmed");
        }
    });

    facilityButtons.forEach(button => {
        button.classList.toggle(
            "active",
            button.dataset.facilityId===selectedFacilityId
        );
    });
}

facilityButtons.forEach(button => {
    button.addEventListener("mouseenter", function () {
        hoveredFacilityId=this.dataset.facilityId;
        updateFacilityHighlight();
    });
    button.addEventListener("mouseleave", function () {
        hoveredFacilityId=null;
        updateFacilityHighlight();
    });

    button.addEventListener("click", function () {
        const clickedId=this.dataset.facilityId;

        if (selectedFacilityId===clickedId) {
            selectedFacilityId = null;
        } else {
            selectedFacilityId = clickedId;
        }
        updateFacilityHighlight();
    });
});

const facilityOverlay=document.getElementById("facilityOverlay");
const overlayClose=document.getElementById("overlayClose");

document.querySelectorAll(".facility-card").forEach(card => {
    card.addEventListener("click", function () {
		if (this.classList.contains("dimmed")) {
		    return;
		}
		
        const data=this.dataset;
		const equipmentContent=this.querySelector(".facility-equipment");

		document.getElementById("overlayEquipment").innerHTML=equipmentContent ? equipmentContent.innerHTML : "";
        document.getElementById("overlayImage").src=data.image;
        document.getElementById("overlayImage").alt=data.name;
        document.getElementById("overlayName").textContent=data.name;
        document.getElementById("overlayDescription").textContent=data.description;
        document.getElementById("overlayLocation").textContent=data.location;
        document.getElementById("overlayCapacity").textContent=data.capacity;
        document.getElementById("overlayHours").textContent=data.openTime+ " - " +data.closeTime;
        document.getElementById("overlayRate").textContent="RM " + Number(data.rate).toFixed(2);
        document.getElementById("overlayRules").textContent=data.rules;
		
        const statusElement = document.getElementById("overlayStatus");
        if (data.status==="available") {
            statusElement.textContent="Available";
            statusElement.className="status-available";
        } else {
            statusElement.textContent="Unavailable";
            statusElement.className="status-unavailable";
        }

        facilityOverlay.classList.add("active");
        document.body.style.overflow = "hidden";
    });
});

overlayClose.addEventListener("click", function () {
    closeFacilityOverlay();
});

facilityOverlay.addEventListener("click", function (event) {
    if (event.target===facilityOverlay) {
        closeFacilityOverlay();
    }
});

function closeFacilityOverlay() {
    facilityOverlay.classList.remove("active");
    document.body.style.overflow="";
}

document.addEventListener("keydown", function (event) {
    if (event.key==="Escape" &&
        facilityOverlay.classList.contains("active")) {
        closeFacilityOverlay();
    }
});
