#!/usr/bin/env python3
"""Builds the Picture Words content: one illustration per word plus Tamil, Telugu and Hindi names.

Illustrations are Microsoft Fluent Emoji "Flat" artwork (MIT licence,
https://github.com/microsoft/fluentui-emoji). They are rendered once to WebP here, so every phone
shows the same picture (system emoji look different on every brand).

Run:  python3 tools/pictures/build_pictures.py --fluent ../fluentui-emoji
Needs rsvg-convert and Pillow with WebP.

The Tamil, Telugu and Hindi names are AI-drafted everyday words and still need a native
speaker's check, like the rest of the regional text in this app.
"""
import argparse
import io
import json
import os
import subprocess
import sys

from PIL import Image

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT_DIR = os.path.join(REPO, "app/src/main/assets/pictures")
OUT_JSON = os.path.join(REPO, "app/src/main/assets/content/visual_words.json")
SIZE = 224

# word, Fluent asset folder, Tamil, Telugu, Hindi, group
ITEMS = [
    # fruits
    ("Banana", "Banana", "வாழைப்பழம்", "అరటిపండు", "केला", "fruits"),
    ("Apple", "Red apple", "ஆப்பிள்", "ఆపిల్", "सेब", "fruits"),
    ("Mango", "Mango", "மாம்பழம்", "మామిడిపండు", "आम", "fruits"),
    ("Grapes", "Grapes", "திராட்சை", "ద్రాక్ష", "अंगूर", "fruits"),
    ("Lemon", "Lemon", "எலுமிச்சை", "నిమ్మకాయ", "नींबू", "fruits"),
    ("Watermelon", "Watermelon", "தர்பூசணி", "పుచ్చకాయ", "तरबूज़", "fruits"),
    ("Pineapple", "Pineapple", "அன்னாசி", "అనాస", "अनानास", "fruits"),
    ("Coconut", "Coconut", "தேங்காய்", "కొబ్బరికాయ", "नारियल", "fruits"),
    ("Orange", "Tangerine", "ஆரஞ்சு", "నారింజ", "संतरा", "fruits"),
    ("Strawberry", "Strawberry", "ஸ்ட்ராபெர்ரி", "స్ట్రాబెర్రీ", "स्ट्रॉबेरी", "fruits"),
    ("Pear", "Pear", "பேரிக்காய்", "బేరి పండు", "नाशपाती", "fruits"),
    ("Cherry", "Cherries", "செர்ரி", "చెర్రీ", "चेरी", "fruits"),
    ("Melon", "Melon", "முலாம்பழம்", "కర్బూజ", "खरबूज़ा", "fruits"),
    ("Peach", "Peach", "பீச் பழம்", "పీచ్ పండు", "आड़ू", "fruits"),
    # vegetables
    ("Tomato", "Tomato", "தக்காளி", "టమాటా", "टमाटर", "vegetables"),
    ("Potato", "Potato", "உருளைக்கிழங்கு", "బంగాళాదుంప", "आलू", "vegetables"),
    ("Carrot", "Carrot", "கேரட்", "క్యారెట్", "गाजर", "vegetables"),
    ("Onion", "Onion", "வெங்காயம்", "ఉల్లిపాయ", "प्याज़", "vegetables"),
    ("Garlic", "Garlic", "பூண்டு", "వెల్లుల్లి", "लहसुन", "vegetables"),
    ("Ginger", "Ginger root", "இஞ்சி", "అల్లం", "अदरक", "vegetables"),
    ("Brinjal", "Eggplant", "கத்தரிக்காய்", "వంకాయ", "बैंगन", "vegetables"),
    ("Cucumber", "Cucumber", "வெள்ளரிக்காய்", "దోసకాయ", "खीरा", "vegetables"),
    ("Chilli", "Hot pepper", "மிளகாய்", "మిరపకాయ", "मिर्च", "vegetables"),
    ("Capsicum", "Bell pepper", "குடைமிளகாய்", "క్యాప్సికమ్", "शिमला मिर्च", "vegetables"),
    ("Mushroom", "Brown mushroom", "காளான்", "పుట్టగొడుగు", "मशरूम", "vegetables"),
    ("Corn", "Ear of corn", "மக்காச்சோளம்", "మొక్కజొన్న", "मक्का", "vegetables"),
    ("Peas", "Pea pod", "பட்டாணி", "బఠాణీ", "मटर", "vegetables"),
    ("Peanuts", "Peanuts", "வேர்க்கடலை", "వేరుశెనగ", "मूंगफली", "vegetables"),
    ("Broccoli", "Broccoli", "ப்ரோக்கோலி", "బ్రోకలీ", "ब्रोकली", "vegetables"),
    ("Greens", "Leafy green", "கீரை", "ఆకుకూర", "हरी पत्तेदार सब्ज़ी", "vegetables"),
    # food
    ("Bread", "Bread", "ரொட்டி", "బ్రెడ్", "ब्रेड", "food"),
    ("Egg", "Egg", "முட்டை", "గుడ్డు", "अंडा", "food"),
    ("Rice", "Cooked rice", "சாதம்", "అన్నం", "चावल", "food"),
    ("Milk", "Glass of milk", "பால்", "పాలు", "दूध", "food"),
    ("Honey", "Honey pot", "தேன்", "తేనె", "शहद", "food"),
    ("Butter", "Butter", "வெண்ணெய்", "వెన్న", "मक्खन", "food"),
    ("Cheese", "Cheese wedge", "பாலாடைக்கட்டி", "జున్ను", "चीज़", "food"),
    ("Salt", "Salt", "உப்பு", "ఉప్పు", "नमक", "food"),
    ("Tea", "Hot beverage", "தேநீர்", "టీ", "चाय", "food"),
    ("Biscuit", "Cookie", "பிஸ்கட்", "బిస్కెట్", "बिस्कुट", "food"),
    ("Cake", "Birthday cake", "கேக்", "కేక్", "केक", "food"),
    ("Ice cream", "Ice cream", "ஐஸ்கிரீம்", "ఐస్‌క్రీమ్", "आइसक्रीम", "food"),
    ("Chocolate", "Chocolate bar", "சாக்லேட்", "చాక్లెట్", "चॉकलेट", "food"),
    ("Popcorn", "Popcorn", "பாப்கார்ன்", "పాప్‌కార్న్", "पॉपकॉर्न", "food"),
    ("Curry", "Curry rice", "குழம்பு சாதம்", "కూర అన్నం", "करी चावल", "food"),
    ("Chapati", "Flatbread", "சப்பாத்தி", "చపాతీ", "रोटी", "food"),
    ("Sandwich", "Sandwich", "சாண்ட்விச்", "శాండ్‌విచ్", "सैंडविच", "food"),
    ("Pizza", "Pizza", "பீட்சா", "పిజ్జా", "पिज़्ज़ा", "food"),
    # animals
    ("Cow", "Cow", "பசு", "ఆవు", "गाय", "animals"),
    ("Buffalo", "Water buffalo", "எருமை", "గేదె", "भैंस", "animals"),
    ("Ox", "Ox", "காளை", "ఎద్దు", "बैल", "animals"),
    ("Dog", "Dog", "நாய்", "కుక్క", "कुत्ता", "animals"),
    ("Cat", "Cat", "பூனை", "పిల్లి", "बिल्ली", "animals"),
    ("Elephant", "Elephant", "யானை", "ఏనుగు", "हाथी", "animals"),
    ("Tiger", "Tiger", "புலி", "పులి", "बाघ", "animals"),
    ("Lion", "Lion", "சிங்கம்", "సింహం", "शेर", "animals"),
    ("Horse", "Horse", "குதிரை", "గుర్రం", "घोड़ा", "animals"),
    ("Goat", "Goat", "ஆடு", "మేక", "बकरी", "animals"),
    ("Monkey", "Monkey", "குரங்கு", "కోతి", "बंदर", "animals"),
    ("Camel", "Camel", "ஒட்டகம்", "ఒంటె", "ऊँट", "animals"),
    ("Rabbit", "Rabbit", "முயல்", "కుందేలు", "खरगोश", "animals"),
    ("Deer", "Deer", "மான்", "జింక", "हिरन", "animals"),
    ("Bear", "Bear", "கரடி", "ఎలుగుబంటి", "भालू", "animals"),
    ("Fox", "Fox", "நரி", "నక్క", "लोमड़ी", "animals"),
    ("Wolf", "Wolf", "ஓநாய்", "తోడేలు", "भेड़िया", "animals"),
    ("Pig", "Pig", "பன்றி", "పంది", "सूअर", "animals"),
    ("Mouse", "Mouse", "எலி", "ఎలుక", "चूहा", "animals"),
    ("Squirrel", "Chipmunk", "அணில்", "ఉడుత", "गिलहरी", "animals"),
    ("Donkey", "Donkey", "கழுதை", "గాడిద", "गधा", "animals"),
    ("Giraffe", "Giraffe", "ஒட்டகச்சிவிங்கி", "జిరాఫీ", "जिराफ़", "animals"),
    ("Zebra", "Zebra", "வரிக்குதிரை", "జీబ్రా", "ज़ेबरा", "animals"),
    ("Kangaroo", "Kangaroo", "கங்காரு", "కంగారూ", "कंगारू", "animals"),
    ("Bat", "Bat", "வௌவால்", "గబ్బిలం", "चमगादड़", "animals"),
    ("Snake", "Snake", "பாம்பு", "పాము", "साँप", "animals"),
    ("Lizard", "Lizard", "பல்லி", "బల్లి", "छिपकली", "animals"),
    ("Frog", "Frog", "தவளை", "కప్ప", "मेंढक", "animals"),
    ("Turtle", "Turtle", "ஆமை", "తాబేలు", "कछुआ", "animals"),
    ("Crocodile", "Crocodile", "முதலை", "మొసలి", "मगरमच्छ", "animals"),
    # water life
    ("Fish", "Fish", "மீன்", "చేప", "मछली", "water"),
    ("Crab", "Crab", "நண்டு", "పీత", "केकड़ा", "water"),
    ("Prawn", "Shrimp", "இறால்", "రొయ్య", "झींगा", "water"),
    ("Octopus", "Octopus", "ஆக்டோபஸ்", "ఆక్టోపస్", "ऑक्टोपस", "water"),
    ("Dolphin", "Dolphin", "டால்பின்", "డాల్ఫిన్", "डॉल्फ़िन", "water"),
    ("Whale", "Spouting whale", "திமிங்கலம்", "తిమింగలం", "व्हेल", "water"),
    # birds and insects
    ("Hen", "Chicken", "கோழி", "కోడి", "मुर्गी", "birds"),
    ("Rooster", "Rooster", "சேவல்", "కోడిపుంజు", "मुर्गा", "birds"),
    ("Duck", "Duck", "வாத்து", "బాతు", "बत्तख", "birds"),
    ("Peacock", "Peacock", "மயில்", "నెమలి", "मोर", "birds"),
    ("Parrot", "Parrot", "கிளி", "చిలుక", "तोता", "birds"),
    ("Owl", "Owl", "ஆந்தை", "గుడ్లగూబ", "उल्लू", "birds"),
    ("Eagle", "Eagle", "கழுகு", "గరుడ పక్షి", "गरुड़", "birds"),
    ("Dove", "Dove", "புறா", "పావురం", "कबूतर", "birds"),
    ("Swan", "Swan", "அன்னம்", "హంస", "हंस", "birds"),
    ("Butterfly", "Butterfly", "வண்ணத்துப்பூச்சி", "సీతాకోకచిలుక", "तितली", "birds"),
    ("Bee", "Honeybee", "தேனீ", "తేనెటీగ", "मधुमक्खी", "birds"),
    ("Ant", "Ant", "எறும்பு", "చీమ", "चींटी", "birds"),
    ("Mosquito", "Mosquito", "கொசு", "దోమ", "मच्छर", "birds"),
    ("Spider", "Spider", "சிலந்தி", "సాలీడు", "मकड़ी", "birds"),
    ("Snail", "Snail", "நத்தை", "నత్త", "घोंघा", "birds"),
    # home
    ("Chair", "Chair", "நாற்காலி", "కుర్చీ", "कुर्सी", "home"),
    ("Bed", "Bed", "கட்டில்", "మంచం", "पलंग", "home"),
    ("Door", "Door", "கதவு", "తలుపు", "दरवाज़ा", "home"),
    ("Window", "Window", "ஜன்னல்", "కిటికీ", "खिड़की", "home"),
    ("Key", "Key", "சாவி", "తాళం చెవి", "चाबी", "home"),
    ("Lock", "Locked", "பூட்டு", "తాళం", "ताला", "home"),
    ("Umbrella", "Umbrella", "குடை", "గొడుగు", "छाता", "home"),
    ("Clock", "Alarm clock", "கடிகாரம்", "గడియారం", "घड़ी", "home"),
    ("Watch", "Watch", "கைக்கடிகாரம்", "చేతి గడియారం", "कलाई घड़ी", "home"),
    ("Candle", "Candle", "மெழுகுவர்த்தி", "కొవ్వొత్తి", "मोमबत्ती", "home"),
    ("Oil lamp", "Diya lamp", "அகல் விளக்கு", "ప్రమిద", "दीया", "home"),
    ("Bulb", "Light bulb", "மின்விளக்கு", "బల్బు", "बल्ब", "home"),
    ("Broom", "Broom", "துடைப்பம்", "చీపురు", "झाड़ू", "home"),
    ("Bucket", "Bucket", "வாளி", "బకెట్", "बाल्टी", "home"),
    ("Soap", "Soap", "சோப்பு", "సబ్బు", "साबुन", "home"),
    ("Toothbrush", "Toothbrush", "பல் துலக்கி", "టూత్‌బ్రష్", "टूथब्रश", "home"),
    ("Mirror", "Mirror", "கண்ணாடி", "అద్దం", "दर्पण", "home"),
    ("Scissors", "Scissors", "கத்தரிக்கோல்", "కత్తెర", "कैंची", "home"),
    ("Knife", "Kitchen knife", "கத்தி", "కత్తి", "चाकू", "home"),
    ("Spoon", "Spoon", "கரண்டி", "చెంచా", "चम्मच", "home"),
    ("Teapot", "Teapot", "தேநீர்க் கெண்டி", "టీపాట్", "केतली", "home"),
    ("Basket", "Basket", "கூடை", "బుట్ట", "टोकरी", "home"),
    ("Ladder", "Ladder", "ஏணி", "నిచ్చెన", "सीढ़ी", "home"),
    # things
    ("Hammer", "Hammer", "சுத்தியல்", "సుత్తి", "हथौड़ा", "things"),
    ("Axe", "Axe", "கோடரி", "గొడ్డలి", "कुल्हाड़ी", "things"),
    ("Telephone", "Telephone", "தொலைபேசி", "టెలిఫోన్", "टेलीफ़ोन", "things"),
    ("Mobile phone", "Mobile phone", "கைப்பேசி", "సెల్‌ఫోన్", "मोबाइल फ़ोन", "things"),
    ("Television", "Television", "தொலைக்காட்சி", "టెలివిజన్", "टेलीविज़न", "things"),
    ("Radio", "Radio", "வானொலி", "రేడియో", "रेडियो", "things"),
    ("Camera", "Camera", "கேமரா", "కెమెరా", "कैमरा", "things"),
    ("Laptop", "Laptop", "மடிக்கணினி", "ల్యాప్‌టాప్", "लैपटॉप", "things"),
    ("Book", "Closed book", "புத்தகம்", "పుస్తకం", "किताब", "things"),
    ("Pencil", "Pencil", "பென்சில்", "పెన్సిల్", "पेंसिल", "things"),
    ("Pen", "Fountain pen", "பேனா", "పెన్ను", "क़लम", "things"),
    ("Envelope", "Envelope", "தபால் உறை", "కవరు", "लिफ़ाफ़ा", "things"),
    ("Newspaper", "Newspaper", "செய்தித்தாள்", "వార్తాపత్రిక", "अख़बार", "things"),
    ("Calendar", "Tear-off calendar", "நாட்காட்டி", "క్యాలెండర్", "कैलेंडर", "things"),
    ("Bell", "Bell", "மணி", "గంట", "घंटी", "things"),
    ("Spectacles", "Glasses", "மூக்குக்கண்ணாடி", "కళ్లద్దాలు", "चश्मा", "things"),
    ("School bag", "Backpack", "புத்தகப் பை", "స్కూల్ బ్యాగ్", "बस्ता", "things"),
    ("Purse", "Purse", "பணப்பை", "పర్సు", "बटुआ", "things"),
    ("Coin", "Coin", "நாணயம்", "నాణెం", "सिक्का", "things"),
    ("Ring", "Ring", "மோதிரம்", "ఉంగరం", "अंगूठी", "things"),
    ("Crown", "Crown", "கிரீடம்", "కిరీటం", "मुकुट", "things"),
    ("Kite", "Kite", "பட்டம்", "గాలిపటం", "पतंग", "things"),
    ("Balloon", "Balloon", "பலூன்", "బెలూన్", "गुब्बारा", "things"),
    ("Drum", "Drum", "மேளம்", "డప్పు", "ढोल", "things"),
    ("Flute", "Flute", "புல்லாங்குழல்", "వేణువు", "बाँसुरी", "things"),
    ("Violin", "Violin", "வயலின்", "వయోలిన్", "वायलिन", "things"),
    ("Thread", "Thread", "நூல்", "దారం", "धागा", "things"),
    ("Needle", "Sewing needle", "ஊசி", "సూది", "सुई", "things"),
    ("Magnet", "Magnet", "காந்தம்", "అయస్కాంతం", "चुंबक", "things"),
    ("Thermometer", "Thermometer", "வெப்பமானி", "థర్మామీటర్", "थर्मामीटर", "things"),
    ("Tablet", "Pill", "மாத்திரை", "మాత్ర", "गोली", "things"),
    ("Stethoscope", "Stethoscope", "ஸ்டெதஸ்கோப்", "స్టెతస్కోప్", "स्टेथोस्कोप", "things"),
    ("Battery", "Battery", "மின்கலம்", "బ్యాటరీ", "बैटरी", "things"),
    ("Anchor", "Anchor", "நங்கூரம்", "లంగరు", "लंगर", "things"),
    ("Compass", "Compass", "திசைகாட்டி", "దిక్సూచి", "कम्पास", "things"),
    ("Wheel", "Wheel", "சக்கரம்", "చక్రం", "पहिया", "things"),
    ("Gift", "Wrapped gift", "பரிசு", "బహుమతి", "उपहार", "things"),
    # clothes
    ("Sari", "Sari", "புடவை", "చీర", "साड़ी", "clothes"),
    ("Coat", "Coat", "கோட்", "కోటు", "कोट", "clothes"),
    ("Socks", "Socks", "காலுறை", "సాక్సులు", "मोज़े", "clothes"),
    ("Gloves", "Gloves", "கையுறை", "చేతి తొడుగులు", "दस्ताने", "clothes"),
    ("Cap", "Billed cap", "தொப்பி", "టోపీ", "टोपी", "clothes"),
    ("Shoe", "Running shoe", "காலணி", "బూటు", "जूता", "clothes"),
    ("Slipper", "Thong sandal", "செருப்பு", "చెప్పు", "चप्पल", "clothes"),
    ("Tie", "Necktie", "டை", "టై", "टाई", "clothes"),
    ("Scarf", "Scarf", "கழுத்துத் துண்டு", "మఫ్లర్", "दुपट्टा", "clothes"),
    # transport
    ("Bicycle", "Bicycle", "மிதிவண்டி", "సైకిల్", "साइकिल", "transport"),
    ("Bus", "Bus", "பேருந்து", "బస్సు", "बस", "transport"),
    ("Train", "Locomotive", "ரயில்", "రైలు", "रेलगाड़ी", "transport"),
    ("Aeroplane", "Airplane", "விமானம்", "విమానం", "हवाई जहाज़", "transport"),
    ("Auto rickshaw", "Auto rickshaw", "ஆட்டோ", "ఆటో", "ऑटो रिक्शा", "transport"),
    ("Car", "Automobile", "கார்", "కారు", "कार", "transport"),
    ("Motorbike", "Motorcycle", "மோட்டார் சைக்கிள்", "మోటార్ సైకిల్", "मोटरसाइकिल", "transport"),
    ("Ship", "Ship", "கப்பல்", "ఓడ", "जहाज़", "transport"),
    ("Boat", "Sailboat", "படகு", "పడవ", "नाव", "transport"),
    ("Tractor", "Tractor", "டிராக்டர்", "ట్రాక్టర్", "ट्रैक्टर", "transport"),
    ("Ambulance", "Ambulance", "ஆம்புலன்ஸ்", "అంబులెన్స్", "एम्बुलेंस", "transport"),
    ("Helicopter", "Helicopter", "ஹெலிகாப்டர்", "హెలికాప్టర్", "हेलीकॉप्टर", "transport"),
    ("Rocket", "Rocket", "ராக்கெட்", "రాకెట్", "रॉकेट", "transport"),
    ("Fire engine", "Fire engine", "தீயணைப்பு வண்டி", "అగ్నిమాపక వాహనం", "दमकल", "transport"),
    # nature
    ("Sun", "Sun", "சூரியன்", "సూర్యుడు", "सूरज", "nature"),
    ("Cloud", "Cloud", "மேகம்", "మేఘం", "बादल", "nature"),
    ("Rainbow", "Rainbow", "வானவில்", "ఇంద్రధనుస్సు", "इंद्रधनुष", "nature"),
    ("Fire", "Fire", "நெருப்பு", "నిప్పు", "आग", "nature"),
    ("Mountain", "Mountain", "மலை", "కొండ", "पहाड़", "nature"),
    ("Volcano", "Volcano", "எரிமலை", "అగ్నిపర్వతం", "ज्वालामुखी", "nature"),
    ("Tree", "Deciduous tree", "மரம்", "చెట్టు", "पेड़", "nature"),
    ("Palm tree", "Palm tree", "தென்னை மரம்", "కొబ్బరి చెట్టు", "नारियल का पेड़", "nature"),
    ("Rose", "Rose", "ரோஜா", "గులాబీ", "गुलाब", "nature"),
    ("Lotus", "Lotus", "தாமரை", "తామర", "कमल", "nature"),
    ("Sunflower", "Sunflower", "சூரியகாந்தி", "పొద్దుతిరుగుడు పువ్వు", "सूरजमुखी", "nature"),
    ("Hibiscus", "Hibiscus", "செம்பருத்தி", "మందార", "गुड़हल", "nature"),
    ("Sapling", "Seedling", "நாற்று", "మొలక", "पौधा", "nature"),
    ("Cactus", "Cactus", "கள்ளிச்செடி", "బ్రహ్మజెముడు", "नागफनी", "nature"),
    ("Leaf", "Fallen leaf", "இலை", "ఆకు", "पत्ता", "nature"),
    ("Feather", "Feather", "இறகு", "ఈక", "पंख", "nature"),
    ("Rock", "Rock", "பாறை", "బండ", "चट्टान", "nature"),
    ("Wood", "Wood", "மரக்கட்டை", "కట్టె", "लकड़ी", "nature"),
    # places
    ("House", "House", "வீடு", "ఇల్లు", "घर", "places"),
    ("Hut", "Hut", "குடிசை", "గుడిసె", "झोपड़ी", "places"),
    ("Temple", "Hindu temple", "கோயில்", "గుడి", "मंदिर", "places"),
    ("Mosque", "Mosque", "மசூதி", "మసీదు", "मस्जिद", "places"),
    ("Church", "Church", "தேவாலயம்", "చర్చి", "गिरजाघर", "places"),
    ("School", "School", "பள்ளி", "పాఠశాల", "विद्यालय", "places"),
    ("Hospital", "Hospital", "மருத்துவமனை", "ఆసుపత్రి", "अस्पताल", "places"),
    ("Bank", "Bank", "வங்கி", "బ్యాంకు", "बैंक", "places"),
    ("Post box", "Postbox", "தபால் பெட்டி", "తపాలా పెట్టె", "डाक पेटी", "places"),
    ("Tent", "Tent", "கூடாரம்", "గుడారం", "तंबू", "places"),
    ("Factory", "Factory", "தொழிற்சாலை", "కర్మాగారం", "कारखाना", "places"),
    # body
    ("Eye", "Eye", "கண்", "కన్ను", "आँख", "body"),
    ("Tooth", "Tooth", "பல்", "పన్ను", "दाँत", "body"),
    ("Tongue", "Tongue", "நாக்கு", "నాలుక", "जीभ", "body"),
    ("Mouth", "Mouth", "வாய்", "నోరు", "मुँह", "body"),
    ("Brain", "Brain", "மூளை", "మెదడు", "दिमाग़", "body"),
    ("Lungs", "Lungs", "நுரையீரல்", "ఊపిరితిత్తులు", "फेफड़े", "body"),
    ("Bone", "Bone", "எலும்பு", "ఎముక", "हड्डी", "body"),
    # games
    ("Cricket", "Cricket game", "கிரிக்கெட்", "క్రికెట్", "क्रिकेट", "games"),
    ("Football", "Soccer ball", "கால்பந்து", "ఫుట్‌బాల్", "फ़ुटबॉल", "games"),
    ("Badminton", "Badminton", "இறகுப்பந்து", "బ్యాడ్మింటన్", "बैडमिंटन", "games"),
    ("Chess", "Chess pawn", "சதுரங்கம்", "చదరంగం", "शतरंज", "games"),
    ("Trophy", "Trophy", "வெற்றிக் கோப்பை", "ట్రోఫీ", "ट्रॉफ़ी", "games"),
]


def slug(word):
    return word.lower().replace(" ", "_")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--fluent", required=True)
    args = ap.parse_args()
    os.makedirs(OUT_DIR, exist_ok=True)
    for f in os.listdir(OUT_DIR):
        os.remove(os.path.join(OUT_DIR, f))
    out = []
    seen = set()
    for word, asset, ta, te, hi, group in ITEMS:
        assert word.lower() not in seen, word
        seen.add(word.lower())
        folder = os.path.join(args.fluent, "assets", asset, "Flat")
        svgs = [f for f in os.listdir(folder) if f.endswith(".svg")]
        if len(svgs) != 1:
            sys.exit(f"{asset}: expected one flat svg, found {svgs}")
        png = subprocess.run(["rsvg-convert", "-w", str(SIZE), "-h", str(SIZE), os.path.join(folder, svgs[0])],
                             check=True, capture_output=True).stdout
        img = Image.open(io.BytesIO(png)).convert("RGBA")
        img.save(os.path.join(OUT_DIR, slug(word) + ".webp"), "WEBP", quality=82, method=6)
        out.append({"word": word, "image": slug(word), "ta": ta, "te": te, "hi": hi, "group": group})
    with open(OUT_JSON, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=1)
    total = sum(os.path.getsize(os.path.join(OUT_DIR, f)) for f in os.listdir(OUT_DIR))
    print(len(out), "pictures,", total // 1024, "KB")


if __name__ == "__main__":
    main()
