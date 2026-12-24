document.addEventListener("DOMContentLoaded", function () {
    const viewport=document.getElementById("facilityCarousel");
    const track=document.getElementById("carouselTrack");

    if (!viewport || !track) return;
    const originalCards=Array.from(track.children);
    const totalCards=originalCards.length;

    if (totalCards<=1) return;
    originalCards.forEach(card=>{
        track.appendChild(card.cloneNode(true));
    });

    let currentIndex=0;
    let timer=null;
    let isPaused=false;
    let isTransitioning=false;
	let cardWidth=0;

    function getVisibleCards() {
        if (window.innerWidth<=480) return 1;
        if (window.innerWidth<=768) return 2;
        if (window.innerWidth<=1200) return 3;
        return 4;
    }

	function updateCardWidths() {
	    const visibleCards=getVisibleCards();
	    cardWidth=viewport.clientWidth/visibleCards;

	    document.querySelectorAll(".carousel-card").forEach(card => {
	        card.style.width=`${cardWidth}px`;
	    });
	}
	
	function updateCarousel(animate=true) {
	    track.style.transition = animate ? "transform 0.7s ease" : "none";
	    track.style.transform=`translateX(-${currentIndex * cardWidth}px)`;
	}

    function moveNext() {
        if(isPaused || isTransitioning) return;
        isTransitioning=true;
        currentIndex++;
        updateCarousel(true);
    }

    track.addEventListener("transitionend", function() {
        if (currentIndex>=totalCards) {
            currentIndex=0;
            updateCarousel(false);
        }
        isTransitioning=false;
    });

    function startTimer() {
        clearInterval(timer);
        timer=setInterval(() => {moveNext();}, 3000);
    }

    function stopTimer() {
        clearInterval(timer);
    }

    viewport.addEventListener("mouseenter", function () {
        isPaused=true;
        stopTimer();
    });

    viewport.addEventListener("mouseleave", function () {
        isPaused=false;
        if (!isTransitioning) startTimer();
    });

    window.addEventListener("resize", function () {
		updateCardWidths();
        updateCarousel(false);
    });

	updateCardWidths();
    updateCarousel(false);
    startTimer();

});
