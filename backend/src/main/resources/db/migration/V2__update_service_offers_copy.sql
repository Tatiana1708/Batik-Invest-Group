-- V2 : mise a jour des fiches de prestations (contenu commercial 2026).

update service_offers set
    title = 'Électricité bâtiment',
    short_description = 'Étude, conception, installation et sécurisation des réseaux électriques : éclairage, prises, climatisation, équipements et protections.',
    description = 'L''électricité est au cœur de tout bâtiment moderne. Nous étudions les projets d''installation électrique, concevons, installons et sécurisons l''ensemble des réseaux qui alimentent un bâtiment en énergie : éclairage, prises, climatisation, équipements et systèmes de protection.' || chr(10) ||
                  'Nous intervenons de la conception à la réalisation.' || chr(10) ||
                  'Notre objectif : des installations électriques fiables, esthétiques, économiques et conformes aux normes en vigueur.',
    benefits = 'Étude et conception des installations électriques' || chr(10) ||
               'Réalisation des plans d''implantation' || chr(10) ||
               'Plans unifilaires et multifilaires' || chr(10) ||
               'Installation des équipements électriques' || chr(10) ||
               'Domotique, éclairage intelligent et énergies renouvelables' || chr(10) ||
               'Mise aux normes, sécurité et maintenance' || chr(10) ||
               'Piquets et prises de terre (maisons, immeubles, grandes surfaces)',
    updated_at = now()
where slug = 'electricite';

update service_offers set
    title = 'Installation sanitaire',
    short_description = 'Réseaux d''alimentation en eau et d''évacuation : des installations propres, bien pensées et durables pour un confort quotidien.',
    description = 'L''installation sanitaire consiste à mettre en place l''ensemble des réseaux d''alimentation en eau et d''évacuation dans un bâtiment, pour garantir confort, hygiène et durabilité.' || chr(10) ||
                  'Des installations propres, bien pensées et durables, pour un confort quotidien sans souci.',
    benefits = 'Étude et conception des réseaux sanitaires' || chr(10) ||
               'Alimentation en eau froide et en eau chaude' || chr(10) ||
               'Équipements sanitaires : WC, lavabos, douches, baignoires, éviers' || chr(10) ||
               'Évacuation des eaux usées et des eaux vannes' || chr(10) ||
               'Chauffe-eau, surpresseurs et réservoirs' || chr(10) ||
               'Dépannage, entretien et mise aux normes',
    updated_at = now()
where slug = 'sanitaire';

update service_offers set
    title = 'Peinture en bâtiment',
    short_description = 'Peinture intérieure et extérieure, ravalement de façades et finitions décoratives : protéger les surfaces et valoriser votre espace.',
    description = 'La peinture est la touche finale qui donne vie et caractère à un bâtiment, à une maison. Elle protège les surfaces tout en apportant esthétique, propreté et valeur à votre espace.' || chr(10) ||
                  'Un travail soigné, propre et fini dans les délais, pour un résultat qui valorise votre bâtiment.',
    benefits = 'Peinture intérieure des maisons, appartements, bureaux et grandes surfaces' || chr(10) ||
               'Peinture extérieure et ravalement de façades' || chr(10) ||
               'Préparation des supports : enduit, ponçage, traitement anti-humidité' || chr(10) ||
               'Peinture décorative, effets spéciaux et revêtements muraux' || chr(10) ||
               'Entrepôts, centres commerciaux, écoles, hôpitaux' || chr(10) ||
               'Peintures de qualité, durables et adaptées à chaque surface',
    updated_at = now()
where slug = 'peinture';

update service_offers set
    title = 'Jardinage et entretien des espaces verts',
    short_description = 'Création et entretien de jardins et espaces extérieurs : un cadre de vie agréable, sain et valorisant.',
    description = 'Un espace vert bien entretenu, c''est un cadre de vie agréable, sain et valorisant. Nous nous occupons de la création et de l''entretien de vos jardins et espaces extérieurs.' || chr(10) ||
                  'Votre espace reste toujours propre, vert et accueillant, sans que vous ayez à vous en soucier.',
    benefits = 'Création et aménagement de jardins' || chr(10) ||
               'Tonte de pelouse, taille des haies et arbustes' || chr(10) ||
               'Plantation de fleurs, arbres et plantes décoratives' || chr(10) ||
               'Nettoyage et désherbage des espaces verts' || chr(10) ||
               'Entretien régulier des villas, entreprises, hôtels et espaces publics' || chr(10) ||
               'Arrosage, fertilisation et traitement des plantes',
    updated_at = now()
where slug = 'jardinage';
